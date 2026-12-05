/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.fingerprint;

import org.odpi.openmetadata.adapters.connectors.surveyaction.seal.ContentSeal;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * ContentFingerprints reads every regular file beneath a directory and works out:
 * <ul>
 *     <li>The content fingerprint of each file: the SHA-256 hash of its bytes.</li>
 *     <li>The content fingerprint of each directory that has files beneath it: the SHA-256 hash of one line for
 *     each of those files, in path order.  A line is the path of the file relative to the directory, a tab, the
 *     content fingerprint of the file and a new line.</li>
 * </ul>
 * The fingerprint of a directory therefore depends only on the relative paths and the content of the files
 * beneath it.  It does not depend on where the directory is, what it is called, or when the files were written,
 * so a copy of a directory has the same fingerprint as the original.
 * <br><br>
 * Symbolic links are not followed and empty directories do not count.  A directory with a file beneath it that
 * can not be read has no fingerprint, because its content is not known.
 */
public class ContentFingerprints
{
    /**
     * The algorithm used for the fingerprints.
     */
    public static final String ALGORITHM = ContentSeal.ALGORITHM;

    private final Map<String, String>  fileFingerprints      = new TreeMap<>();
    private final Map<String, String>  directoryFingerprints = new TreeMap<>();
    private final Map<String, Integer> directoryFileCounts   = new TreeMap<>();
    private final Set<String>          unreadableFiles       = new TreeSet<>();
    private long                       bytesRead             = 0L;


    /**
     * Read the files beneath a directory.
     *
     * @param root directory
     * @throws IOException a directory can not be listed
     */
    public ContentFingerprints(File root) throws IOException
    {
        Path rootPath = root.toPath();

        Files.walkFileTree(rootPath, new SimpleFileVisitor<>()
        {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes)
            {
                if (attributes.isRegularFile())
                {
                    String relativePath = rootPath.relativize(file).toString().replace(File.separatorChar, '/');

                    try
                    {
                        fileFingerprints.put(relativePath, ContentSeal.hashFile(file.toFile()));
                        bytesRead = bytesRead + attributes.size();
                    }
                    catch (IOException unreadable)
                    {
                        unreadableFiles.add(relativePath);
                    }
                }

                return FileVisitResult.CONTINUE;
            }


            @Override
            public FileVisitResult visitFileFailed(Path file, IOException error)
            {
                unreadableFiles.add(rootPath.relativize(file).toString().replace(File.separatorChar, '/'));

                return FileVisitResult.CONTINUE;
            }
        });

        this.fingerprintDirectories();
    }


    /**
     * Work out the fingerprints from the fingerprints of the files.  This constructor is for tests.
     *
     * @param fileFingerprints map of relative path to content fingerprint
     * @param unreadableFiles relative paths of the files that could not be read
     */
    ContentFingerprints(Map<String, String> fileFingerprints,
                        Set<String>         unreadableFiles)
    {
        this.fileFingerprints.putAll(fileFingerprints);
        this.unreadableFiles.addAll(unreadableFiles);

        this.fingerprintDirectories();
    }


    /**
     * Work out the fingerprint of each directory from the fingerprints of the files beneath it.
     */
    private void fingerprintDirectories()
    {
        /*
         * The directories whose content is not completely known.
         */
        Set<String> incompleteDirectories = new HashSet<>();

        for (String unreadableFile : unreadableFiles)
        {
            incompleteDirectories.addAll(getDirectories(unreadableFile));
        }

        /*
         * The files are in path order, and stripping the same directory from the front of each path keeps
         * them in order, so each directory's digest receives its lines in the order of the relative paths.
         */
        Map<String, MessageDigest> digests = new TreeMap<>();

        for (Map.Entry<String, String> file : fileFingerprints.entrySet())
        {
            for (String directory : getDirectories(file.getKey()))
            {
                if (! incompleteDirectories.contains(directory))
                {
                    MessageDigest digest = digests.get(directory);

                    if (digest == null)
                    {
                        digest = getDigest();
                        digests.put(directory, digest);
                    }

                    String relativePath = directory.isEmpty() ? file.getKey() : file.getKey().substring(directory.length() + 1);

                    digest.update((relativePath + "\t" + file.getValue() + "\n").getBytes(StandardCharsets.UTF_8));

                    directoryFileCounts.merge(directory, 1, Integer::sum);
                }
            }
        }

        for (Map.Entry<String, MessageDigest> digest : digests.entrySet())
        {
            directoryFingerprints.put(digest.getKey(), HexFormat.of().formatHex(digest.getValue().digest()));
        }
    }


    /**
     * Return the directories that a file is beneath: the root (the empty string) and each directory on the way
     * down to the file.
     *
     * @param relativePath path of the file relative to the root
     * @return relative paths of the directories
     */
    private static Set<String> getDirectories(String relativePath)
    {
        Set<String> directories = new TreeSet<>();

        directories.add("");

        int separator = relativePath.indexOf('/');

        while (separator != -1)
        {
            directories.add(relativePath.substring(0, separator));

            separator = relativePath.indexOf('/', separator + 1);
        }

        return directories;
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
     * Return the content fingerprint of a file or directory.
     *
     * @param relativePath its path relative to the root (the empty string for the root itself)
     * @return fingerprint, or null if there is none
     */
    public String getFingerprint(String relativePath)
    {
        String fingerprint = directoryFingerprints.get(relativePath);

        if (fingerprint == null)
        {
            fingerprint = fileFingerprints.get(relativePath);
        }

        return fingerprint;
    }


    /**
     * Return the content fingerprints of the files.
     *
     * @return map of relative path to fingerprint
     */
    public Map<String, String> getFileFingerprints()
    {
        return fileFingerprints;
    }


    /**
     * Return the content fingerprints of the directories.  The root is the empty string.
     *
     * @return map of relative path to fingerprint
     */
    public Map<String, String> getDirectoryFingerprints()
    {
        return directoryFingerprints;
    }


    /**
     * Return the number of files beneath a directory that has a fingerprint.
     *
     * @param relativePath its path relative to the root (the empty string for the root itself)
     * @return count
     */
    public int getFileCount(String relativePath)
    {
        return directoryFileCounts.getOrDefault(relativePath, 0);
    }


    /**
     * Return the files that could not be read.
     *
     * @return relative paths
     */
    public Set<String> getUnreadableFiles()
    {
        return unreadableFiles;
    }


    /**
     * Return the number of bytes read.
     *
     * @return count
     */
    public long getBytesRead()
    {
        return bytesRead;
    }
}
