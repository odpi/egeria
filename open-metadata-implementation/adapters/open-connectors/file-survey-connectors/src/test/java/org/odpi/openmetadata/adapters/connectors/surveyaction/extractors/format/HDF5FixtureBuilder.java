/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * HDF5FixtureBuilder writes small HDF5 files, byte by byte, from the HDF5 file format specification.  There is
 * no HDF5 library in the build, so the tests of the header reader use the files that this class writes.  It
 * writes the two generations of the format: the original one (superblock version 0, version 1 object headers
 * and groups held as symbol tables) and the later one (superblock version 2, version 2 object headers and
 * groups whose links are in the object header).
 */
class HDF5FixtureBuilder
{
    private final ByteBuffer file = ByteBuffer.allocate(16384).order(ByteOrder.LITTLE_ENDIAN);
    private final long       baseAddress;
    private int              next;


    /**
     * Constructor.
     *
     * @param baseAddress where the superblock goes: 0, or 512 for a file with a user block
     * @param superblockSize bytes to leave for the superblock
     */
    HDF5FixtureBuilder(int baseAddress,
                       int superblockSize)
    {
        this.baseAddress = baseAddress;
        this.next        = baseAddress + superblockSize;
    }


    /**
     * Return the file.
     *
     * @return bytes
     */
    byte[] getBytes()
    {
        byte[] bytes = new byte[next];

        System.arraycopy(file.array(), 0, bytes, 0, next);

        return bytes;
    }


    /**
     * Write a block at the next free address, which is a multiple of eight.
     *
     * @param block bytes
     * @return address of the block, relative to the base address
     */
    long write(byte[] block)
    {
        int address = next;

        file.position(address);
        file.put(block);

        next = (address + block.length + 7) & ~7;

        return address - baseAddress;
    }


    /**
     * Write the version 0 superblock.
     *
     * @param rootObjectHeader address of the object header of the root group
     */
    void writeSuperblockV0(long rootObjectHeader)
    {
        ByteBuffer block = ByteBuffer.allocate(96).order(ByteOrder.LITTLE_ENDIAN);

        block.put(HDF5HeaderReader.SIGNATURE);
        block.put(new byte[]{0, 0, 0, 0, 0, 8, 8, 0});
        block.putShort((short) 4).putShort((short) 16).putInt(0);
        block.putLong(baseAddress).putLong(-1L).putLong(next - baseAddress).putLong(-1L);
        block.putLong(0L).putLong(rootObjectHeader).putInt(0).putInt(0);

        file.position((int) baseAddress);
        file.put(block.array());
    }


    /**
     * Write the version 2 superblock.
     *
     * @param rootObjectHeader address of the object header of the root group
     */
    void writeSuperblockV2(long rootObjectHeader)
    {
        ByteBuffer block = ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN);

        block.put(HDF5HeaderReader.SIGNATURE);
        block.put(new byte[]{2, 8, 8, 0});
        block.putLong(baseAddress).putLong(-1L).putLong(next - baseAddress).putLong(rootObjectHeader).putInt(0);

        file.position((int) baseAddress);
        file.put(block.array());
    }


    /**
     * Write a version 1 object header.
     *
     * @param messages messages, each made by messageV1
     * @return address
     */
    long objectHeaderV1(List<byte[]> messages)
    {
        byte[]     body  = join(messages);
        ByteBuffer block = ByteBuffer.allocate(16 + body.length).order(ByteOrder.LITTLE_ENDIAN);

        block.put((byte) 1).put((byte) 0).putShort((short) messages.size()).putInt(1).putInt(body.length).putInt(0);
        block.put(body);

        return write(block.array());
    }


    /**
     * Make a message for a version 1 object header.
     *
     * @param type message type
     * @param data message
     * @return bytes
     */
    static byte[] messageV1(int    type,
                            byte[] data)
    {
        int        size  = (data.length + 7) & ~7;
        ByteBuffer block = ByteBuffer.allocate(8 + size).order(ByteOrder.LITTLE_ENDIAN);

        block.putShort((short) type).putShort((short) size).putInt(0);
        block.put(data);

        return block.array();
    }


    /**
     * Write a version 2 object header.
     *
     * @param messages messages, each made by messageV2
     * @return address
     */
    long objectHeaderV2(List<byte[]> messages)
    {
        byte[]     body  = join(messages);
        ByteBuffer block = ByteBuffer.allocate(7 + body.length + 4).order(ByteOrder.LITTLE_ENDIAN);

        block.put("OHDR".getBytes(StandardCharsets.US_ASCII)).put((byte) 2).put((byte) 0).put((byte) body.length);
        block.put(body);

        return write(block.array());
    }


    /**
     * Write a continuation block for a version 2 object header.
     *
     * @param messages messages, each made by messageV2
     * @return the continuation message that points to the block
     */
    byte[] continuationV2(List<byte[]> messages)
    {
        byte[]     body  = join(messages);
        ByteBuffer block = ByteBuffer.allocate(4 + body.length + 4).order(ByteOrder.LITTLE_ENDIAN);

        block.put("OCHK".getBytes(StandardCharsets.US_ASCII));
        block.put(body);

        long address = write(block.array());

        return messageV2(0x10, ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).putLong(address).putLong(block.capacity()).array());
    }


    /**
     * Make a message for a version 2 object header.
     *
     * @param type message type
     * @param data message
     * @return bytes
     */
    static byte[] messageV2(int    type,
                            byte[] data)
    {
        ByteBuffer block = ByteBuffer.allocate(4 + data.length).order(ByteOrder.LITTLE_ENDIAN);

        block.put((byte) type).putShort((short) data.length).put((byte) 0);
        block.put(data);

        return block.array();
    }


    /**
     * Write the index of a group that is held as a symbol table: a local heap for the names, a symbol table
     * node for the objects and a B-tree node that points to it.
     *
     * @param children name and object header address of each object in the group
     * @return symbol table message
     */
    byte[] symbolTable(Map<String, Long> children)
    {
        ByteArrayOutputStream names       = new ByteArrayOutputStream();
        List<Integer>         nameOffsets = new ArrayList<>();

        names.writeBytes(new byte[8]);

        for (String name : children.keySet())
        {
            nameOffsets.add(names.size());
            names.writeBytes(pad(name.getBytes(StandardCharsets.UTF_8), name.length() + 1));
        }

        long segmentAddress = write(names.toByteArray());

        ByteBuffer heap = ByteBuffer.allocate(32).order(ByteOrder.LITTLE_ENDIAN);

        heap.put("HEAP".getBytes(StandardCharsets.US_ASCII)).putInt(0).putLong(names.size()).putLong(-1L).putLong(segmentAddress);

        long heapAddress = write(heap.array());

        ByteBuffer node = ByteBuffer.allocate(8 + (children.size() * 40)).order(ByteOrder.LITTLE_ENDIAN);
        int        i    = 0;

        node.put("SNOD".getBytes(StandardCharsets.US_ASCII)).put((byte) 1).put((byte) 0).putShort((short) children.size());

        for (Long objectHeader : children.values())
        {
            node.putLong(nameOffsets.get(i++)).putLong(objectHeader).putInt(0).putInt(0).put(new byte[16]);
        }

        long nodeAddress = write(node.array());

        ByteBuffer tree = ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN);

        tree.put("TREE".getBytes(StandardCharsets.US_ASCII)).put((byte) 0).put((byte) 0).putShort((short) 1);
        tree.putLong(-1L).putLong(-1L).putLong(0L).putLong(nodeAddress).putLong(nameOffsets.get(nameOffsets.size() - 1));

        long treeAddress = write(tree.array());

        return ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).putLong(treeAddress).putLong(heapAddress).array();
    }


    /**
     * Make a link message for a hard link.
     *
     * @param name name of the object
     * @param objectHeader address of its object header
     * @return message
     */
    static byte[] hardLink(String name,
                           long   objectHeader)
    {
        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);

        return ByteBuffer.allocate(3 + nameBytes.length + 8).order(ByteOrder.LITTLE_ENDIAN)
                         .put((byte) 1).put((byte) 0).put((byte) nameBytes.length).put(nameBytes).putLong(objectHeader).array();
    }


    /**
     * Make a link message for a soft link.
     *
     * @param name name of the link
     * @param target path that it points to
     * @return message
     */
    static byte[] softLink(String name,
                           String target)
    {
        byte[] nameBytes   = name.getBytes(StandardCharsets.UTF_8);
        byte[] targetBytes = target.getBytes(StandardCharsets.UTF_8);

        return ByteBuffer.allocate(4 + nameBytes.length + 2 + targetBytes.length).order(ByteOrder.LITTLE_ENDIAN)
                         .put((byte) 1).put((byte) 0x08).put((byte) 1).put((byte) nameBytes.length).put(nameBytes)
                         .putShort((short) targetBytes.length).put(targetBytes).array();
    }


    /**
     * Make a version 1 dataspace message.
     *
     * @param dimensions size of each dimension
     * @return message
     */
    static byte[] dataspaceV1(long... dimensions)
    {
        ByteBuffer block = ByteBuffer.allocate(8 + (dimensions.length * 8)).order(ByteOrder.LITTLE_ENDIAN);

        block.put((byte) 1).put((byte) dimensions.length).put((byte) 0).put((byte) 0).putInt(0);

        for (long dimension : dimensions)
        {
            block.putLong(dimension);
        }

        return block.array();
    }


    /**
     * Make a version 2 dataspace message.
     *
     * @param dimensions size of each dimension
     * @return message
     */
    static byte[] dataspaceV2(long... dimensions)
    {
        ByteBuffer block = ByteBuffer.allocate(4 + (dimensions.length * 8)).order(ByteOrder.LITTLE_ENDIAN);

        block.put((byte) 2).put((byte) dimensions.length).put((byte) 0).put((byte) ((dimensions.length == 0) ? 0 : 1));

        for (long dimension : dimensions)
        {
            block.putLong(dimension);
        }

        return block.array();
    }


    /**
     * Make a datatype message for a little-endian IEEE floating point number.
     *
     * @param size number of bytes
     * @return message
     */
    static byte[] floatType(int size)
    {
        return ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN)
                         .put((byte) 0x11).put((byte) 0x20).put((byte) (size * 8 - 1)).put((byte) 0).putInt(size)
                         .putShort((short) 0).putShort((short) (size * 8))
                         .put((byte) ((size == 8) ? 52 : 23)).put((byte) ((size == 8) ? 11 : 8)).put((byte) 0).put((byte) ((size == 8) ? 52 : 23))
                         .putInt((size == 8) ? 1023 : 127).array();
    }


    /**
     * Make a datatype message for a little-endian integer.
     *
     * @param size number of bytes
     * @param signed is it signed?
     * @return message
     */
    static byte[] integerType(int     size,
                              boolean signed)
    {
        return ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
                         .put((byte) 0x10).put((byte) (signed ? 0x08 : 0x00)).put((byte) 0).put((byte) 0).putInt(size)
                         .putShort((short) 0).putShort((short) (size * 8)).array();
    }


    /**
     * Make a datatype message for a fixed length string.
     *
     * @param size number of bytes
     * @return message
     */
    static byte[] stringType(int size)
    {
        return ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                         .put((byte) 0x13).put((byte) 0).put((byte) 0).put((byte) 0).putInt(size).array();
    }


    /**
     * Make a version 1 attribute message, in which each part is padded to a multiple of eight bytes.
     *
     * @param name name of the attribute
     * @param datatype datatype message
     * @param dataspace dataspace message
     * @param value value
     * @return message
     */
    static byte[] attributeV1(String name,
                              byte[] datatype,
                              byte[] dataspace,
                              byte[] value)
    {
        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        byte[] header    = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                                     .put((byte) 1).put((byte) 0).putShort((short) (nameBytes.length + 1))
                                     .putShort((short) datatype.length).putShort((short) dataspace.length).array();

        return join(List.of(header, pad(nameBytes, nameBytes.length + 1), pad(datatype, datatype.length), pad(dataspace, dataspace.length), value));
    }


    /**
     * Make a version 3 attribute message, which has no padding.
     *
     * @param name name of the attribute
     * @param datatype datatype message
     * @param dataspace dataspace message
     * @param value value
     * @return message
     */
    static byte[] attributeV3(String name,
                              byte[] datatype,
                              byte[] dataspace,
                              byte[] value)
    {
        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        byte[] header    = ByteBuffer.allocate(9).order(ByteOrder.LITTLE_ENDIAN)
                                     .put((byte) 3).put((byte) 0).putShort((short) (nameBytes.length + 1))
                                     .putShort((short) datatype.length).putShort((short) dataspace.length).put((byte) 1).array();

        return join(List.of(header, nameBytes, new byte[1], datatype, dataspace, value));
    }


    /**
     * Copy bytes into a block whose length is a multiple of eight.
     *
     * @param bytes bytes
     * @param length number of bytes needed, before rounding up
     * @return block
     */
    static byte[] pad(byte[] bytes,
                      int    length)
    {
        byte[] block = new byte[(length + 7) & ~7];

        System.arraycopy(bytes, 0, block, 0, bytes.length);

        return block;
    }


    /**
     * Join blocks together.
     *
     * @param blocks blocks
     * @return one block
     */
    static byte[] join(List<byte[]> blocks)
    {
        ByteArrayOutputStream joined = new ByteArrayOutputStream();

        for (byte[] block : blocks)
        {
            joined.writeBytes(block);
        }

        return joined.toByteArray();
    }
}
