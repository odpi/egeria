/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/**
 * DirectoryFingerprinter calculates a change fingerprint for a directory and the directories beneath it.
 * The fingerprint of a directory is a hash of the names, sizes and last modified times of its files, and the
 * names and fingerprints of its directories - a Merkle tree.  If the fingerprint of a directory is the same
 * as it was in an earlier survey, nothing beneath it has been added, removed, renamed, resized or rewritten.
 * <br><br>
 * The files are not opened, so the fingerprint is cheap to calculate.  It is a change detector and nothing
 * more.  It is not a hash of the content of the files and it is not evidence that the content is unaltered:
 * a file that is rewritten with content of the same length, and has its last modified time put back, has the
 * same fingerprint.
 */
class DirectoryFingerprinter
{
    /**
     * The name of the algorithm, which is recorded with each fingerprint.
     */
    static final String ALGORITHM = "MerkleTree(name,size,lastModified)/SHA-256";

    private final Map<String, String> fingerprints = new HashMap<>();
    private final int                 maxDepth;


    /**
     * Calculate the fingerprints for a directory tree.
     *
     * @param rootDirectory top of the tree
     * @param maxDepth how many levels of directory beneath the root to keep the fingerprints for (0 keeps
     *                 only the fingerprint of the root directory)
     */
    DirectoryFingerprinter(File rootDirectory,
                           int  maxDepth)
    {
        this.maxDepth = maxDepth;

        this.fingerprint(rootDirectory, "", 0);
    }


    /**
     * Return the fingerprint of a directory.
     *
     * @param relativePath path of the directory relative to the root directory, using / as the separator.
     *                     The root directory is the empty string.
     * @return fingerprint in hexadecimal, or null if the directory is deeper than the fingerprints are kept for
     */
    String getFingerprint(String relativePath)
    {
        return fingerprints.get((relativePath == null) ? "" : relativePath);
    }


    /**
     * Return the directories that have a fingerprint.
     *
     * @return map of relative path to fingerprint
     */
    Map<String, String> getFingerprints()
    {
        return fingerprints;
    }


    /**
     * Return the number of directories that have a fingerprint.
     *
     * @return count
     */
    int getFingerprintCount()
    {
        return fingerprints.size();
    }


    /**
     * Calculate the fingerprint of a directory.
     *
     * @param directory directory
     * @param relativePath its path relative to the root directory
     * @param depth number of levels beneath the root directory
     * @return fingerprint in hexadecimal
     */
    private String fingerprint(File   directory,
                               String relativePath,
                               int    depth)
    {
        MessageDigest digest;

        try
        {
            digest = MessageDigest.getInstance("SHA-256");
        }
        catch (NoSuchAlgorithmException notPossible)
        {
            /*
             * Every Java runtime is required to provide SHA-256.
             */
            throw new IllegalStateException(notPossible);
        }

        File[] nestedFiles = directory.listFiles();

        if (nestedFiles == null)
        {
            update(digest, "unreadable");
        }
        else
        {
            /*
             * The order that a file system lists its files in is not defined, so they are sorted.
             */
            Arrays.sort(nestedFiles, Comparator.comparing(File::getName));

            for (File nestedFile : nestedFiles)
            {
                String name = nestedFile.getName();

                if (Files.isSymbolicLink(nestedFile.toPath()))
                {
                    /*
                     * Links are not followed: what they point to is outside this directory, and a link back
                     * up the tree would never end.
                     */
                    update(digest, "L|" + name);
                }
                else if (nestedFile.isDirectory())
                {
                    update(digest, "D|" + name + "|" + this.fingerprint(nestedFile,
                                                                         relativePath.isEmpty() ? name : relativePath + "/" + name,
                                                                         depth + 1));
                }
                else
                {
                    update(digest, "F|" + name + "|" + nestedFile.length() + "|" + nestedFile.lastModified());
                }
            }
        }

        StringBuilder hexadecimal = new StringBuilder();

        for (byte digestByte : digest.digest())
        {
            hexadecimal.append(String.format("%02x", digestByte));
        }

        if (depth <= maxDepth)
        {
            fingerprints.put(relativePath, hexadecimal.toString());
        }

        return hexadecimal.toString();
    }


    /**
     * Add an entry to a digest.  Each entry ends with a character that cannot be part of a file name, so that
     * two entries cannot be confused with one longer one.
     *
     * @param digest digest
     * @param entry entry to add
     */
    private void update(MessageDigest digest,
                        String        entry)
    {
        digest.update(entry.getBytes(StandardCharsets.UTF_8));
        digest.update((byte) 0);
    }
}
