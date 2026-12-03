/* SPDX-License-Identifier: Apache 2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.seal;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * ContentSeal creates the manifest for sealed content and compares the content with its manifest later.
 * <br><br>
 * The members of sealed content are the regular files in the sealed directory and the directories beneath it,
 * or the sealed file itself.  Symbolic links are not followed and are not members.  The manifest holds the
 * relative path, size, last modified time and SHA-256 content hash of each member.
 * <br><br>
 * This class only reads the sealed content.  The one file it writes is the manifest, and it refuses to write
 * that inside the sealed content, or over an existing file.
 */
public class ContentSeal
{
    /**
     * The algorithm used to hash the content of each member, and the manifest.
     */
    public static final String ALGORITHM = "SHA-256";

    private static final int          BUFFER_SIZE   = 1024 * 1024;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();


    /**
     * Private constructor - this class has only static methods.
     */
    private ContentSeal()
    {
    }


    /**
     * Return the hash of the content of a file.
     *
     * @param file file to read
     * @return hash in hexadecimal
     * @throws IOException the file can not be read
     */
    public static String hashFile(File file) throws IOException
    {
        MessageDigest digest = getDigest();
        byte[]        buffer = new byte[BUFFER_SIZE];

        try (InputStream inputStream = Files.newInputStream(file.toPath()))
        {
            int bytesRead = inputStream.read(buffer);

            while (bytesRead != -1)
            {
                digest.update(buffer, 0, bytesRead);
                bytesRead = inputStream.read(buffer);
            }
        }

        return HexFormat.of().formatHex(digest.digest());
    }


    /**
     * Return the hash of some bytes.
     *
     * @param bytes bytes to hash
     * @return hash in hexadecimal
     */
    static String hashBytes(byte[] bytes)
    {
        return HexFormat.of().formatHex(getDigest().digest(bytes));
    }


    /**
     * Return a new digest.
     *
     * @return digest
     */
    private static MessageDigest getDigest()
    {
        try
        {
            return MessageDigest.getInstance(ALGORITHM);
        }
        catch (NoSuchAlgorithmException notPossible)
        {
            /*
             * Every Java runtime is required to supply SHA-256.
             */
            throw new IllegalStateException(notPossible);
        }
    }


    /**
     * Return the regular files in the sealed content, keyed by their path relative to its root, in path order.
     * For a sealed file, the one entry is keyed by the name of the file.
     *
     * @param root sealed file or directory
     * @return map of relative path to file
     * @throws IOException a directory can not be listed
     */
    static Map<String, File> listMembers(File root) throws IOException
    {
        Map<String, File> members  = new TreeMap<>();
        Path              rootPath = root.toPath();

        if (Files.isRegularFile(rootPath, LinkOption.NOFOLLOW_LINKS))
        {
            members.put(root.getName(), root);

            return members;
        }

        Files.walkFileTree(rootPath, new SimpleFileVisitor<>()
        {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes)
            {
                if (attributes.isRegularFile())
                {
                    members.put(rootPath.relativize(file).toString().replace(File.separatorChar, '/'), file.toFile());
                }

                return FileVisitResult.CONTINUE;
            }
        });

        return members;
    }


    /**
     * Read every member of the content and return the manifest that describes it.
     *
     * @param root file or directory to seal
     * @param sealedElementGUID unique identifier of the element that describes the content
     * @param rootPathName path name of the content, as it is catalogued
     * @param sealedBy who, or what, is sealing the content
     * @param sealedTime when the content is sealed
     * @return manifest
     * @throws IOException a member can not be read - the content can not be sealed
     */
    public static SealManifest createManifest(File   root,
                                              String sealedElementGUID,
                                              String rootPathName,
                                              String sealedBy,
                                              Date   sealedTime) throws IOException
    {
        List<SealManifestMember> members   = new ArrayList<>();
        long                     totalSize = 0L;

        for (Map.Entry<String, File> member : listMembers(root).entrySet())
        {
            File file = member.getValue();
            long size = file.length();

            members.add(new SealManifestMember(member.getKey(), size, file.lastModified(), hashFile(file)));

            totalSize = totalSize + size;
        }

        return new SealManifest(SealManifest.CURRENT_VERSION,
                                sealedElementGUID,
                                rootPathName,
                                ALGORITHM,
                                Instant.ofEpochMilli(sealedTime.getTime()).toString(),
                                sealedBy,
                                members.size(),
                                totalSize,
                                members);
    }


    /**
     * Return whether a file is the root of the sealed content or inside it.
     *
     * @param file file to test
     * @param root sealed file or directory
     * @return boolean
     * @throws IOException the path names can not be resolved
     */
    static boolean isInside(File file, File root) throws IOException
    {
        Path filePath = file.getCanonicalFile().toPath();
        Path rootPath = root.getCanonicalFile().toPath();

        return filePath.startsWith(rootPath);
    }


    /**
     * Write a manifest to a new file.  The file must not exist and must not be inside the sealed content.
     *
     * @param manifest manifest to write
     * @param manifestFile where to write it
     * @param root the sealed file or directory
     * @return hash of the bytes written - the manifest fingerprint
     * @throws IOException the manifest can not be written
     */
    public static String writeManifest(SealManifest manifest,
                                       File         manifestFile,
                                       File         root) throws IOException
    {
        if (isInside(manifestFile, root))
        {
            throw new IOException("The manifest file " + manifestFile + " is inside the content that it seals (" + root + ")");
        }

        byte[] bytes = OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsBytes(manifest);

        if (manifestFile.getParentFile() != null)
        {
            Files.createDirectories(manifestFile.getParentFile().toPath());
        }

        Files.write(manifestFile.toPath(), bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);

        return hashBytes(bytes);
    }


    /**
     * Compare sealed content with its manifest.
     *
     * @param root the sealed file or directory
     * @param manifestFile the manifest file
     * @param manifestFingerprint the hash of the manifest that was recorded when the content was sealed
     * @param level how thorough to be (QUICK or FULL)
     * @return what was found
     */
    public static SealVerification verify(File                  root,
                                          File                  manifestFile,
                                          String                manifestFingerprint,
                                          SealVerificationLevel level)
    {
        SealVerification verification = new SealVerification(level);
        SealManifest     manifest;

        try
        {
            byte[] bytes = Files.readAllBytes(manifestFile.toPath());

            if ((manifestFingerprint == null) || (! manifestFingerprint.equalsIgnoreCase(hashBytes(bytes))))
            {
                verification.setManifestAltered("The manifest " + manifestFile + " does not have the fingerprint recorded when the content was sealed");

                return verification;
            }

            manifest = OBJECT_MAPPER.readValue(bytes, SealManifest.class);
        }
        catch (IOException error)
        {
            verification.setManifestUnavailable("The manifest " + manifestFile + " can not be read: " + error.getClass().getSimpleName() + " " + error.getMessage());

            return verification;
        }

        verify(root, manifest, verification);

        return verification;
    }


    /**
     * Compare sealed content with the members listed in its manifest.
     *
     * @param root the sealed file or directory
     * @param manifest the manifest
     * @param verification receives what is found
     */
    static void verify(File             root,
                       SealManifest     manifest,
                       SealVerification verification)
    {
        boolean     sealedFile    = ! root.isDirectory();
        Set<String> manifestPaths = new HashSet<>();

        if (manifest.members() != null)
        {
            for (SealManifestMember member : manifest.members())
            {
                manifestPaths.add(member.path());
                verification.incrementCheckedCount();

                /*
                 * A sealed file is found where its catalog entry says it is; its name is not part of the seal.
                 */
                File file = sealedFile ? root : new File(root, member.path().replace('/', File.separatorChar));

                if (! Files.isRegularFile(file.toPath(), LinkOption.NOFOLLOW_LINKS))
                {
                    verification.getMissingMembers().add(member.path());
                }
                else if (file.length() != member.size())
                {
                    verification.getChangedMembers().add(member.path());
                }
                else if (verification.getLevel() == SealVerificationLevel.FULL)
                {
                    try
                    {
                        if (! hashFile(file).equalsIgnoreCase(member.hash()))
                        {
                            verification.getChangedMembers().add(member.path());
                        }
                    }
                    catch (IOException notReadable)
                    {
                        verification.getUnreadableMembers().add(member.path());
                    }
                }
                else if (file.lastModified() != member.lastModified())
                {
                    verification.getChangedMembers().add(member.path());
                }
            }
        }

        if (! sealedFile)
        {
            try
            {
                for (String path : listMembers(root).keySet())
                {
                    if (! manifestPaths.contains(path))
                    {
                        verification.getAddedMembers().add(path);
                    }
                }
            }
            catch (IOException notListable)
            {
                verification.getUnreadableMembers().add(".");
            }
        }
    }
}
