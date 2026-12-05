/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * HDF5HeaderReader reads the structure of an HDF5 file without a native library.  It follows the file's
 * superblock to the root group and walks the groups, reading only the object headers, the group indexes and
 * the names.  It never reads the data of a data set.  It reports each group, each data set with its datatype
 * and shape, and the simple attributes.  It stops when it has read the byte budget.
 * <p>
 * It reads superblock versions 0 to 3, object header versions 1 and 2, groups held as symbol tables
 * (the default layout) and groups whose links are held in the object header (compact layout).  Groups whose
 * links are held in a fractal heap (dense layout), and attributes held the same way, are reported as not read.
 */
class HDF5HeaderReader
{
    static final byte[] SIGNATURE = {(byte) 0x89, 'H', 'D', 'F', '\r', '\n', 0x1a, '\n'};

    private static final int MAX_DEPTH              = 16;
    private static final int MAX_OBJECTS            = 5000;
    private static final int MAX_BLOCK_SIZE         = 1024 * 1024;
    private static final int MAX_HEADER_CHUNKS      = 64;
    private static final int MAX_TREE_DEPTH         = 12;
    private static final int MAX_ATTRIBUTE_ELEMENTS = 8;
    private static final int MAX_SUMMARY_ATTRIBUTES = 6;

    private static final int MESSAGE_DATASPACE      = 0x01;
    private static final int MESSAGE_LINK_INFO      = 0x02;
    private static final int MESSAGE_DATATYPE       = 0x03;
    private static final int MESSAGE_LINK           = 0x06;
    private static final int MESSAGE_ATTRIBUTE      = 0x0C;
    private static final int MESSAGE_CONTINUATION   = 0x10;
    private static final int MESSAGE_SYMBOL_TABLE   = 0x11;
    private static final int MESSAGE_ATTRIBUTE_INFO = 0x15;

    private final RandomAccessFile  file;
    private final long              fileLength;
    private final long              byteBudget;
    private final FormatMetadata    metadata;
    private final Set<Long>         visitedObjects = new HashSet<>();
    private final Map<Long, byte[]> globalHeaps    = new HashMap<>();

    private long    bytesRead        = 0L;
    private long    baseAddress      = 0L;
    private int     sizeOfOffsets    = 8;
    private int     sizeOfLengths    = 8;
    private long    groupCount       = 0L;
    private long    dataSetCount     = 0L;
    private boolean denseLinksNoted  = false;
    private boolean denseAttrsNoted  = false;
    private boolean objectLimitNoted = false;


    /**
     * Thrown when the byte budget is used up.
     */
    static class ByteBudgetException extends IOException
    {
        private static final long serialVersionUID = 1L;

        ByteBudgetException()
        {
            super("byte budget used up");
        }
    }

    private record Message(int type, int flags, byte[] data) {}

    private record Child(String name, long address, String linkType, String target) {}

    private record Datatype(int typeClass, int size, int bits0, int bits1) {}

    private record Dataspace(String shape, long elementCount) {}


    /**
     * Constructor.
     *
     * @param file open file
     * @param byteBudget maximum number of bytes to read
     * @param metadata description to fill in
     * @throws IOException the length of the file is not available
     */
    HDF5HeaderReader(RandomAccessFile file,
                     long             byteBudget,
                     FormatMetadata   metadata) throws IOException
    {
        this.file       = file;
        this.fileLength = file.length();
        this.byteBudget = byteBudget;
        this.metadata   = metadata;
    }


    /**
     * Read the structure of the file into the description.
     *
     * @return false if the file is not an HDF5 file
     * @throws IOException the file cannot be read, or its superblock is not understood
     */
    boolean read() throws IOException
    {
        long superblockAddress = findSuperblock();

        if (superblockAddress < 0)
        {
            return false;
        }

        try
        {
            long rootAddress = readSuperblock(superblockAddress);

            readObject(rootAddress, "/", null, null, 0);
        }
        catch (ByteBudgetException budgetUsed)
        {
            metadata.truncated = true;
            metadata.addNote("The byte budget was used up before all of the groups were read; the groups and data sets listed are those read so far.");
        }

        metadata.addProperty("groupCount", groupCount);
        metadata.addProperty("dataSetCount", dataSetCount);
        metadata.bytesRead = bytesRead;

        return true;
    }


    /**
     * Look for the signature of the file.  It is at the start of the file, or at byte 512, 1024, 2048 and so on
     * when the file begins with a user block.
     *
     * @return address of the superblock or -1
     * @throws IOException the file cannot be read
     */
    private long findSuperblock() throws IOException
    {
        long address = 0L;

        while ((address + SIGNATURE.length <= fileLength) && (address <= 64L * 1024L * 1024L))
        {
            if (Arrays.equals(readBlock(address, SIGNATURE.length), SIGNATURE))
            {
                return address;
            }

            address = (address == 0L) ? 512L : address * 2L;
        }

        return -1L;
    }


    /**
     * Read the superblock.
     *
     * @param superblockAddress where it is
     * @return address of the object header of the root group
     * @throws IOException the superblock is not understood
     */
    private long readSuperblock(long superblockAddress) throws IOException
    {
        byte[] block   = readBlock(superblockAddress, (int) Math.min(136L, fileLength - superblockAddress));
        int    version = block[8] & 0xFF;

        metadata.formatVersion = "superblock version " + version;

        int position;

        if (version <= 1)
        {
            requireLength(block, 24);

            sizeOfOffsets = block[13] & 0xFF;
            sizeOfLengths = block[14] & 0xFF;
            position      = (version == 0) ? 24 : 28;

            checkSizes();
            requireLength(block, position + (6 * sizeOfOffsets));

            baseAddress = readNumber(block, position, sizeOfOffsets);

            /*
             * The base address is followed by the free space address, the end of file address and the
             * driver information address, then the symbol table entry of the root group.  The object header
             * address is the second value in that entry.
             */
            position = position + (4 * sizeOfOffsets) + sizeOfOffsets;

            return readNumber(block, position, sizeOfOffsets);
        }
        else if (version <= 3)
        {
            requireLength(block, 12);

            sizeOfOffsets = block[9] & 0xFF;
            sizeOfLengths = block[10] & 0xFF;

            checkSizes();
            requireLength(block, 12 + (4 * sizeOfOffsets));

            baseAddress = readNumber(block, 12, sizeOfOffsets);

            return readNumber(block, 12 + (3 * sizeOfOffsets), sizeOfOffsets);
        }

        throw new IOException("superblock version " + version + " is not supported");
    }


    /**
     * Check that the sizes in the superblock are ones that can be read.
     *
     * @throws IOException they are not
     */
    private void checkSizes() throws IOException
    {
        if (((sizeOfOffsets != 2) && (sizeOfOffsets != 4) && (sizeOfOffsets != 8)) ||
            ((sizeOfLengths != 2) && (sizeOfLengths != 4) && (sizeOfLengths != 8)))
        {
            throw new IOException("the superblock has offsets of " + sizeOfOffsets + " bytes and lengths of " + sizeOfLengths + " bytes, which are not supported");
        }
    }


    /**
     * Read a group or a data set, and for a group, the objects in it.
     *
     * @param address address of the object header
     * @param path path of the object in the file
     * @param parentPath path of the group it is in
     * @param name name of the object in that group
     * @param depth depth of the object beneath the root group
     * @throws IOException the byte budget is used up
     */
    private void readObject(long   address,
                            String path,
                            String parentPath,
                            String name,
                            int    depth) throws IOException
    {
        if (! visitedObjects.add(address))
        {
            return;
        }

        if (visitedObjects.size() > MAX_OBJECTS)
        {
            if (! objectLimitNoted)
            {
                objectLimitNoted   = true;
                metadata.truncated = true;
                metadata.addNote("The file has more than " + MAX_OBJECTS + " groups and data sets; the rest were not read.");
            }

            return;
        }

        List<Message> messages = readMessages(absolute(address));

        Message       dataspace   = null;
        Message       datatype    = null;
        Message       symbolTable = null;
        List<Message> attributes  = new ArrayList<>();
        List<Message> links       = new ArrayList<>();

        for (Message message : messages)
        {
            switch (message.type())
            {
                case MESSAGE_DATASPACE    -> dataspace = message;
                case MESSAGE_DATATYPE     -> datatype = message;
                case MESSAGE_SYMBOL_TABLE -> symbolTable = message;
                case MESSAGE_ATTRIBUTE    -> attributes.add(message);
                case MESSAGE_LINK         -> links.add(message);
                case MESSAGE_LINK_INFO    -> noteDenseLinks(message, path);
                case MESSAGE_ATTRIBUTE_INFO -> noteDenseAttributes(message, path);
                default -> { }
            }
        }

        Map<String, String> attributeValues = new java.util.LinkedHashMap<>();

        for (Message attribute : attributes)
        {
            readAttribute(attribute, attributeValues);
        }

        if ((dataspace != null) && (datatype != null))
        {
            dataSetCount++;

            metadata.addField(parentPath,
                              name,
                              isShared(datatype) ? "shared datatype" : describe(readDatatype(datatype.data(), 0)),
                              isShared(dataspace) ? null : readDataspace(dataspace.data(), 0).shape(),
                              summarize(attributeValues));
            return;
        }

        if (datatype != null)
        {
            metadata.addMember(path, "datatype", isShared(datatype) ? null : describe(readDatatype(datatype.data(), 0)));
            return;
        }

        groupCount++;

        if (depth == 0)
        {
            for (Map.Entry<String, String> attributeValue : attributeValues.entrySet())
            {
                metadata.addProperty("attribute." + attributeValue.getKey(), attributeValue.getValue());
            }
        }
        else
        {
            metadata.addMember(path, "group", summarize(attributeValues));
        }

        if (depth >= MAX_DEPTH)
        {
            metadata.addNote("The group " + path + " is nested more than " + MAX_DEPTH + " levels deep; its content was not read.");
            return;
        }

        List<Child> children = new ArrayList<>();

        if (symbolTable != null)
        {
            byte[] data = symbolTable.data();

            requireLength(data, 2 * sizeOfOffsets);
            readSymbolTable(readNumber(data, 0, sizeOfOffsets), readNumber(data, sizeOfOffsets, sizeOfOffsets), children);
        }

        for (Message link : links)
        {
            Child child = readLink(link.data());

            if (child != null)
            {
                children.add(child);
            }
        }

        for (Child child : children)
        {
            String childPath = path.endsWith("/") ? path + child.name() : path + "/" + child.name();

            if (child.linkType() != null)
            {
                metadata.addMember(childPath, child.linkType(), child.target());
                continue;
            }

            try
            {
                readObject(child.address(), childPath, path, child.name(), depth + 1);
            }
            catch (ByteBudgetException budgetUsed)
            {
                throw budgetUsed;
            }
            catch (IOException | RuntimeException notRead)
            {
                metadata.addNote("The object " + childPath + " was not read: " + notRead.getMessage());
            }
        }
    }


    /**
     * Read the messages in an object header, following its continuation blocks.
     *
     * @param address absolute address of the object header
     * @return messages
     * @throws IOException the object header is not understood, or the byte budget is used up
     */
    private List<Message> readMessages(long address) throws IOException
    {
        List<Message> messages = new ArrayList<>();
        List<long[]>  chunks   = new ArrayList<>();

        byte[] prefix = readBlock(address, (int) Math.min(40L, fileLength - address));

        requireLength(prefix, 16);

        boolean versionTwo        = (prefix[0] == 'O') && (prefix[1] == 'H') && (prefix[2] == 'D') && (prefix[3] == 'R');
        int     messageHeaderSize = 8;
        int     messageLimit      = Integer.MAX_VALUE;

        if (versionTwo)
        {
            int flags    = prefix[5] & 0xFF;
            int position = 6;

            if ((flags & 0x20) != 0)
            {
                position = position + 16;
            }

            if ((flags & 0x10) != 0)
            {
                position = position + 4;
            }

            int sizeOfChunkSize = 1 << (flags & 0x03);

            requireLength(prefix, position + sizeOfChunkSize);

            chunks.add(new long[]{address + position + sizeOfChunkSize, readNumber(prefix, position, sizeOfChunkSize)});

            messageHeaderSize = ((flags & 0x04) != 0) ? 6 : 4;
        }
        else if (prefix[0] == 1)
        {
            messageLimit = readInteger(prefix, 2, 2);

            chunks.add(new long[]{address + 16, readNumber(prefix, 8, 4)});
        }
        else
        {
            throw new IOException("there is no object header at address " + address);
        }

        int messageCount = 0;

        for (int chunkIndex = 0; (chunkIndex < chunks.size()) && (chunkIndex < MAX_HEADER_CHUNKS); chunkIndex++)
        {
            long[] chunk = chunks.get(chunkIndex);

            if ((chunk[1] <= 0) || (chunk[1] > MAX_BLOCK_SIZE))
            {
                throw new IOException("the object header at address " + address + " has a block of " + chunk[1] + " bytes");
            }

            byte[] block    = readBlock(chunk[0], (int) chunk[1]);
            int    position = 0;

            while ((position + messageHeaderSize <= block.length) && (messageCount < messageLimit))
            {
                int type;
                int size;
                int flags;

                if (versionTwo)
                {
                    type  = block[position] & 0xFF;
                    size  = readInteger(block, position + 1, 2);
                    flags = block[position + 3] & 0xFF;
                }
                else
                {
                    type  = readInteger(block, position, 2);
                    size  = readInteger(block, position + 2, 2);
                    flags = block[position + 4] & 0xFF;
                }

                position = position + messageHeaderSize;

                if (position + size > block.length)
                {
                    break;
                }

                byte[] data = Arrays.copyOfRange(block, position, position + size);

                position = position + size;
                messageCount++;

                if (type == MESSAGE_CONTINUATION)
                {
                    requireLength(data, sizeOfOffsets + sizeOfLengths);

                    long continuationAddress = absolute(readNumber(data, 0, sizeOfOffsets));
                    long continuationLength  = readNumber(data, sizeOfOffsets, sizeOfLengths);

                    if (versionTwo)
                    {
                        /*
                         * A version 2 continuation block starts with the signature OCHK and ends with a checksum.
                         */
                        chunks.add(new long[]{continuationAddress + 4, continuationLength - 8});
                    }
                    else
                    {
                        chunks.add(new long[]{continuationAddress, continuationLength});
                    }
                }
                else if (type != 0)
                {
                    messages.add(new Message(type, flags, data));
                }
            }
        }

        return messages;
    }


    /**
     * Is the message a reference to a message that is stored elsewhere?
     *
     * @param message message
     * @return boolean
     */
    private boolean isShared(Message message)
    {
        return (message.flags() & 0x02) != 0;
    }


    /**
     * Report that the links of a group are in dense storage.
     *
     * @param linkInfo link info message
     * @param path path of the group
     */
    private void noteDenseLinks(Message linkInfo,
                                String  path)
    {
        byte[] data     = linkInfo.data();
        int    position = 2;

        if ((data.length > 1) && ((data[1] & 0x01) != 0))
        {
            position = position + 8;
        }

        if ((data.length >= position + sizeOfOffsets) && (! isUndefined(readNumber(data, position, sizeOfOffsets), sizeOfOffsets)))
        {
            metadata.truncated = true;

            if (! denseLinksNoted)
            {
                denseLinksNoted = true;
                metadata.addNote("The group " + path + " holds its links in a fractal heap (dense storage), which is not read; the objects in it, and in any other group stored this way, are not listed.");
            }
        }
    }


    /**
     * Report that the attributes of an object are in dense storage.
     *
     * @param attributeInfo attribute info message
     * @param path path of the object
     */
    private void noteDenseAttributes(Message attributeInfo,
                                     String  path)
    {
        byte[] data     = attributeInfo.data();
        int    position = 2;

        if ((data.length > 1) && ((data[1] & 0x01) != 0))
        {
            position = position + 2;
        }

        if ((data.length >= position + sizeOfOffsets) && (! isUndefined(readNumber(data, position, sizeOfOffsets), sizeOfOffsets)))
        {
            if (! denseAttrsNoted)
            {
                denseAttrsNoted = true;
                metadata.addNote("The object " + path + " holds its attributes in a fractal heap (dense storage), which is not read; its attributes, and those of any other object stored this way, are not listed.");
            }
        }
    }


    /**
     * Read the names and addresses of the objects in a group that is held as a symbol table.
     *
     * @param treeAddress address of the B-tree
     * @param heapAddress address of the local heap that holds the names
     * @param children list to add to
     * @throws IOException the group is not understood, or the byte budget is used up
     */
    private void readSymbolTable(long        treeAddress,
                                 long        heapAddress,
                                 List<Child> children) throws IOException
    {
        if (isUndefined(treeAddress, sizeOfOffsets) || isUndefined(heapAddress, sizeOfOffsets))
        {
            return;
        }

        byte[] heapHeader = readBlock(absolute(heapAddress), 8 + (2 * sizeOfLengths) + sizeOfOffsets);

        if ((heapHeader[0] != 'H') || (heapHeader[1] != 'E') || (heapHeader[2] != 'A') || (heapHeader[3] != 'P'))
        {
            throw new IOException("there is no local heap at address " + heapAddress);
        }

        long segmentSize    = readNumber(heapHeader, 8, sizeOfLengths);
        long segmentAddress = absolute(readNumber(heapHeader, 8 + (2 * sizeOfLengths), sizeOfOffsets));

        if ((segmentSize <= 0) || (segmentSize > MAX_BLOCK_SIZE))
        {
            throw new IOException("the local heap at address " + heapAddress + " is " + segmentSize + " bytes long");
        }

        byte[] names = readBlock(segmentAddress, (int) Math.min(segmentSize, fileLength - segmentAddress));

        readTreeNode(treeAddress, names, children, 0);
    }


    /**
     * Read a node of the B-tree of a group.
     *
     * @param nodeAddress address of the node
     * @param names names of the objects in the group
     * @param children list to add to
     * @param treeDepth depth in the tree
     * @throws IOException the node is not understood, or the byte budget is used up
     */
    private void readTreeNode(long        nodeAddress,
                              byte[]      names,
                              List<Child> children,
                              int         treeDepth) throws IOException
    {
        if (treeDepth > MAX_TREE_DEPTH)
        {
            throw new IOException("the index of the group is more than " + MAX_TREE_DEPTH + " levels deep");
        }

        byte[] header = readBlock(absolute(nodeAddress), 8 + (2 * sizeOfOffsets));

        if ((header[0] != 'T') || (header[1] != 'R') || (header[2] != 'E') || (header[3] != 'E'))
        {
            throw new IOException("there is no B-tree node at address " + nodeAddress);
        }

        int level       = header[5] & 0xFF;
        int entriesUsed = readInteger(header, 6, 2);
        int entrySize   = sizeOfLengths + sizeOfOffsets;

        if ((header[4] != 0) || (entriesUsed == 0))
        {
            return;
        }

        byte[] entries = readBlock(absolute(nodeAddress) + header.length, entriesUsed * entrySize);

        for (int i = 0; i < entriesUsed; i++)
        {
            long childAddress = readNumber(entries, (i * entrySize) + sizeOfLengths, sizeOfOffsets);

            if (level > 0)
            {
                readTreeNode(childAddress, names, children, treeDepth + 1);
            }
            else
            {
                readSymbolTableNode(childAddress, names, children);
            }
        }
    }


    /**
     * Read a symbol table node: the names and addresses of some of the objects in a group.
     *
     * @param nodeAddress address of the node
     * @param names names of the objects in the group
     * @param children list to add to
     * @throws IOException the node is not understood, or the byte budget is used up
     */
    private void readSymbolTableNode(long        nodeAddress,
                                     byte[]      names,
                                     List<Child> children) throws IOException
    {
        byte[] header = readBlock(absolute(nodeAddress), 8);

        if ((header[0] != 'S') || (header[1] != 'N') || (header[2] != 'O') || (header[3] != 'D'))
        {
            throw new IOException("there is no symbol table node at address " + nodeAddress);
        }

        int symbolCount = readInteger(header, 6, 2);
        int entrySize   = (2 * sizeOfOffsets) + 24;

        if (symbolCount == 0)
        {
            return;
        }

        byte[] entries = readBlock(absolute(nodeAddress) + 8, symbolCount * entrySize);

        for (int i = 0; i < symbolCount; i++)
        {
            long nameOffset    = readNumber(entries, i * entrySize, sizeOfOffsets);
            long objectAddress = readNumber(entries, (i * entrySize) + sizeOfOffsets, sizeOfOffsets);

            if ((nameOffset >= 0) && (nameOffset < names.length))
            {
                children.add(new Child(readString(names, (int) nameOffset, names.length - (int) nameOffset), objectAddress, null, null));
            }
        }
    }


    /**
     * Read a link message: one object in a group whose links are held in its object header.
     *
     * @param data message
     * @return object, or null if the link is not understood
     */
    private Child readLink(byte[] data)
    {
        if (data.length < 4)
        {
            return null;
        }

        int flags    = data[1] & 0xFF;
        int position = 2;
        int linkType = 0;

        if ((flags & 0x08) != 0)
        {
            linkType = data[position] & 0xFF;
            position++;
        }

        if ((flags & 0x04) != 0)
        {
            position = position + 8;
        }

        if ((flags & 0x10) != 0)
        {
            position++;
        }

        int sizeOfNameLength = 1 << (flags & 0x03);

        if (data.length < position + sizeOfNameLength)
        {
            return null;
        }

        long nameLength = readNumber(data, position, sizeOfNameLength);

        position = position + sizeOfNameLength;

        if ((nameLength <= 0) || (nameLength > data.length - position))
        {
            return null;
        }

        String name = new String(data, position, (int) nameLength, StandardCharsets.UTF_8);

        position = position + (int) nameLength;

        if (linkType == 0)
        {
            if (data.length < position + sizeOfOffsets)
            {
                return null;
            }

            return new Child(name, readNumber(data, position, sizeOfOffsets), null, null);
        }

        String target = null;

        if (data.length >= position + 2)
        {
            int targetLength = Math.min(readInteger(data, position, 2), data.length - position - 2);

            if (linkType == 1)
            {
                target = new String(data, position + 2, targetLength, StandardCharsets.UTF_8);
            }
            else if ((linkType == 64) && (targetLength > 1))
            {
                /*
                 * An external link holds a flags byte, then the name of the file and the path of the object in it.
                 */
                target = new String(data, position + 3, targetLength - 1, StandardCharsets.UTF_8).replace('\0', ' ').trim();
            }
        }

        return new Child(name, 0L, (linkType == 1) ? "soft link" : (linkType == 64) ? "external link" : "link", target);
    }


    /**
     * Read an attribute message.
     *
     * @param attribute message
     * @param attributeValues map to add the name and value to
     * @throws IOException the byte budget is used up
     */
    private void readAttribute(Message             attribute,
                               Map<String, String> attributeValues) throws IOException
    {
        byte[] data = attribute.data();

        if ((isShared(attribute)) || (data.length < 8))
        {
            return;
        }

        int version       = data[0] & 0xFF;
        int flags         = (version >= 2) ? data[1] & 0xFF : 0;
        int nameSize      = readInteger(data, 2, 2);
        int datatypeSize  = readInteger(data, 4, 2);
        int dataspaceSize = readInteger(data, 6, 2);
        int position      = (version >= 3) ? 9 : 8;

        if ((version < 1) || (version > 3) || (position + nameSize > data.length))
        {
            return;
        }

        String name = readString(data, position, nameSize);

        position = position + ((version == 1) ? pad(nameSize) : nameSize);

        try
        {
            if ((flags & 0x03) != 0)
            {
                attributeValues.put(name, "(shared datatype)");
                return;
            }

            Datatype  datatype  = readDatatype(data, position);

            position = position + ((version == 1) ? pad(datatypeSize) : datatypeSize);

            Dataspace dataspace = readDataspace(data, position);

            position = position + ((version == 1) ? pad(dataspaceSize) : dataspaceSize);

            attributeValues.put(name, readValue(data, position, datatype, dataspace));
        }
        catch (ByteBudgetException budgetUsed)
        {
            throw budgetUsed;
        }
        catch (IOException | RuntimeException notRead)
        {
            attributeValues.put(name, "(not read)");
        }
    }


    /**
     * Read the value of an attribute as a string.
     *
     * @param data attribute message
     * @param start where the value starts
     * @param datatype its datatype
     * @param dataspace its shape
     * @return value, or a description of its type if the type is not one that is shown
     * @throws IOException the byte budget is used up
     */
    private String readValue(byte[]    data,
                             int       start,
                             Datatype  datatype,
                             Dataspace dataspace) throws IOException
    {
        boolean variableString = (datatype.typeClass() == 9) && ((datatype.bits0() & 0x0F) == 1);
        boolean simple         = ((datatype.typeClass() == 0) && ((datatype.size() == 1) || (datatype.size() == 2) || (datatype.size() == 4) || (datatype.size() == 8))) ||
                                 ((datatype.typeClass() == 1) && ((datatype.size() == 4) || (datatype.size() == 8))) ||
                                 (datatype.typeClass() == 3) ||
                                 (variableString);

        if ((! simple) || (dataspace.elementCount() <= 0))
        {
            return "(" + describe(datatype) + ((dataspace.shape() == null) ? "" : " " + dataspace.shape()) + ")";
        }

        int          elementSize = variableString ? 8 + sizeOfOffsets : datatype.size();
        int          shown       = (int) Math.min(dataspace.elementCount(), MAX_ATTRIBUTE_ELEMENTS);
        List<String> values      = new ArrayList<>();

        for (int i = 0; i < shown; i++)
        {
            int position = start + (i * elementSize);

            if (position + elementSize > data.length)
            {
                break;
            }

            if (variableString)
            {
                values.add(readGlobalHeapString(readNumber(data, position + 4, sizeOfOffsets), readInteger(data, position + 4 + sizeOfOffsets, 4)));
            }
            else if (datatype.typeClass() == 3)
            {
                values.add(readString(data, position, elementSize).trim());
            }
            else
            {
                ByteBuffer buffer = ByteBuffer.wrap(data, position, elementSize);

                buffer.order(((datatype.bits0() & 0x01) == 0) ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);

                if (datatype.typeClass() == 1)
                {
                    values.add((elementSize == 4) ? Float.toString(buffer.getFloat()) : Double.toString(buffer.getDouble()));
                }
                else
                {
                    boolean signed = (datatype.bits0() & 0x08) != 0;

                    values.add(switch (elementSize)
                    {
                        case 1  -> signed ? Byte.toString(buffer.get()) : Integer.toString(buffer.get() & 0xFF);
                        case 2  -> signed ? Short.toString(buffer.getShort()) : Integer.toString(buffer.getShort() & 0xFFFF);
                        case 4  -> signed ? Integer.toString(buffer.getInt()) : Long.toString(buffer.getInt() & 0xFFFFFFFFL);
                        default -> signed ? Long.toString(buffer.getLong()) : Long.toUnsignedString(buffer.getLong());
                    });
                }
            }
        }

        if ((dataspace.elementCount() == 1) && (values.size() == 1))
        {
            return values.get(0);
        }

        return "[" + String.join(", ", values) + ((dataspace.elementCount() > values.size()) ? ", ..." : "") + "]";
    }


    /**
     * Read a variable length string from a global heap.
     *
     * @param heapAddress address of the global heap collection
     * @param objectIndex index of the string in the collection
     * @return string
     * @throws IOException the heap is not understood, or the byte budget is used up
     */
    private String readGlobalHeapString(long heapAddress,
                                        int  objectIndex) throws IOException
    {
        if ((heapAddress == 0L) || (isUndefined(heapAddress, sizeOfOffsets)))
        {
            return "";
        }

        byte[] heap = globalHeaps.get(heapAddress);

        if (heap == null)
        {
            byte[] header = readBlock(absolute(heapAddress), 8 + sizeOfLengths);

            if ((header[0] != 'G') || (header[1] != 'C') || (header[2] != 'O') || (header[3] != 'L'))
            {
                throw new IOException("there is no global heap at address " + heapAddress);
            }

            long heapSize = readNumber(header, 8, sizeOfLengths);

            if ((heapSize <= header.length) || (heapSize > MAX_BLOCK_SIZE))
            {
                throw new IOException("the global heap at address " + heapAddress + " is " + heapSize + " bytes long");
            }

            heap = readBlock(absolute(heapAddress), (int) Math.min(heapSize, fileLength - absolute(heapAddress)));

            globalHeaps.put(heapAddress, heap);
        }

        int position = 8 + sizeOfLengths;

        while (position + 8 + sizeOfLengths <= heap.length)
        {
            int  index = readInteger(heap, position, 2);
            long size  = readNumber(heap, position + 8, sizeOfLengths);

            if ((index == 0) || (size < 0) || (size > heap.length))
            {
                break;
            }

            position = position + 8 + sizeOfLengths;

            if (index == objectIndex)
            {
                return new String(heap, position, (int) Math.min(size, heap.length - position), StandardCharsets.UTF_8).replace("\0", "");
            }

            position = position + pad((int) size);
        }

        return "";
    }


    /**
     * Read a datatype message.
     *
     * @param data bytes that hold it
     * @param start where it starts
     * @return datatype
     * @throws IOException there are not enough bytes
     */
    private Datatype readDatatype(byte[] data,
                                  int    start) throws IOException
    {
        if (data.length < start + 8)
        {
            throw new IOException("the datatype is cut short");
        }

        return new Datatype(data[start] & 0x0F, readInteger(data, start + 4, 4), data[start + 1] & 0xFF, data[start + 2] & 0xFF);
    }


    /**
     * Describe a datatype.
     *
     * @param datatype datatype
     * @return description
     */
    private String describe(Datatype datatype)
    {
        String byteOrder = ((datatype.size() > 1) && ((datatype.bits0() & 0x01) != 0)) ? " (big-endian)" : "";

        return switch (datatype.typeClass())
        {
            case 0  -> (((datatype.bits0() & 0x08) != 0) ? "int" : "uint") + (datatype.size() * 8) + byteOrder;
            case 1  -> "float" + (datatype.size() * 8) + byteOrder;
            case 2  -> "time";
            case 3  -> "string(" + datatype.size() + ")";
            case 4  -> "bitfield" + (datatype.size() * 8);
            case 5  -> "opaque(" + datatype.size() + ")";
            case 6  -> "compound(" + (datatype.bits0() | (datatype.bits1() << 8)) + " members, " + datatype.size() + " bytes)";
            case 7  -> "reference";
            case 8  -> "enumeration";
            case 9  -> ((datatype.bits0() & 0x0F) == 1) ? "string (variable length)" : "variable length sequence";
            case 10 -> "array";
            default -> "datatype class " + datatype.typeClass();
        };
    }


    /**
     * Read a dataspace message.
     *
     * @param data bytes that hold it
     * @param start where it starts
     * @return shape and number of elements
     * @throws IOException there are not enough bytes
     */
    private Dataspace readDataspace(byte[] data,
                                    int    start) throws IOException
    {
        if (data.length < start + 4)
        {
            throw new IOException("the dataspace is cut short");
        }

        int version  = data[start] & 0xFF;
        int rank     = data[start + 1] & 0xFF;
        int position = start + ((version == 1) ? 8 : 4);

        if ((version >= 2) && ((data[start + 3] & 0xFF) == 2))
        {
            return new Dataspace("null", 0L);
        }

        if (rank == 0)
        {
            return new Dataspace("scalar", 1L);
        }

        if (data.length < position + (rank * sizeOfLengths))
        {
            throw new IOException("the dataspace is cut short");
        }

        List<String> dimensions   = new ArrayList<>();
        long         elementCount = 1L;

        for (int i = 0; i < rank; i++)
        {
            long dimension = readNumber(data, position + (i * sizeOfLengths), sizeOfLengths);

            dimensions.add(Long.toUnsignedString(dimension));

            elementCount = ((dimension < 0) || (elementCount < 0) || ((dimension != 0) && (elementCount > Long.MAX_VALUE / dimension))) ? -1L : elementCount * dimension;
        }

        return new Dataspace("(" + String.join(", ", dimensions) + ")", elementCount);
    }


    /**
     * Summarize the attributes of a group or data set.
     *
     * @param attributeValues names and values
     * @return summary or null
     */
    private String summarize(Map<String, String> attributeValues)
    {
        if (attributeValues.isEmpty())
        {
            return null;
        }

        List<String> summary = new ArrayList<>();

        for (Map.Entry<String, String> attributeValue : attributeValues.entrySet())
        {
            if (summary.size() >= MAX_SUMMARY_ATTRIBUTES)
            {
                summary.add("...");
                break;
            }

            summary.add(attributeValue.getKey() + "=" + attributeValue.getValue());
        }

        return String.join("; ", summary);
    }


    /**
     * Read a string that ends at a null character or at the end of its space.
     *
     * @param data bytes
     * @param start where it starts
     * @param maxLength the most bytes it can use
     * @return string
     */
    private String readString(byte[] data,
                              int    start,
                              int    maxLength)
    {
        int end   = start;
        int limit = Math.min(data.length, start + maxLength);

        while ((end < limit) && (data[end] != 0))
        {
            end++;
        }

        return new String(data, start, end - start, StandardCharsets.UTF_8);
    }


    /**
     * Round a size up to a multiple of eight.
     *
     * @param size size
     * @return padded size
     */
    private int pad(int size)
    {
        return (size + 7) & ~7;
    }


    /**
     * Turn an address in the file into a position from the start of the file.
     *
     * @param address address
     * @return position
     */
    private long absolute(long address)
    {
        return baseAddress + address;
    }


    /**
     * Is this the value that means "no address"?
     *
     * @param value value
     * @param size number of bytes it was read from
     * @return boolean
     */
    private boolean isUndefined(long value,
                                int  size)
    {
        return (size >= 8) ? (value == -1L) : (value == (1L << (size * 8)) - 1L);
    }


    /**
     * Check that there are enough bytes.
     *
     * @param data bytes
     * @param length number needed
     * @throws IOException there are not
     */
    private void requireLength(byte[] data,
                               int    length) throws IOException
    {
        if (data.length < length)
        {
            throw new IOException("a block of the file is cut short");
        }
    }


    /**
     * Read a little-endian number of up to four bytes.
     *
     * @param data bytes
     * @param position where it starts
     * @param size number of bytes
     * @return number
     */
    private int readInteger(byte[] data,
                            int    position,
                            int    size)
    {
        return (int) (readNumber(data, position, size) & 0x7FFFFFFFL);
    }


    /**
     * Read a little-endian number.
     *
     * @param data bytes
     * @param position where it starts
     * @param size number of bytes
     * @return number
     */
    private long readNumber(byte[] data,
                            int    position,
                            int    size)
    {
        long value = 0L;

        for (int i = size - 1; i >= 0; i--)
        {
            value = (value << 8) | (data[position + i] & 0xFFL);
        }

        return value;
    }


    /**
     * Read a block of the file.
     *
     * @param address position from the start of the file
     * @param length number of bytes
     * @return bytes
     * @throws IOException the block is not in the file, or the byte budget is used up
     */
    private byte[] readBlock(long address,
                             int  length) throws IOException
    {
        if ((address < 0) || (length < 0) || (length > MAX_BLOCK_SIZE) || (address + length > fileLength))
        {
            throw new IOException("a block of " + length + " bytes at address " + address + " is not inside the file");
        }

        if (bytesRead + length > byteBudget)
        {
            throw new ByteBudgetException();
        }

        byte[] block = new byte[length];

        file.seek(address);
        file.readFully(block);

        bytesRead = bytesRead + length;

        return block;
    }
}
