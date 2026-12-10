<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project 2020. -->

![Released](../../../../../../images/egeria-content-status-released.png#pagewidth)

# Open Metadata Archive File Connector

The open metadata archive file connector stores an
open metadata archive as a JSON file.

The file is written gzip-compressed.  Archives are highly repetitive JSON, so compression shrinks them by a factor
of around forty, which keeps the content packs well below the file size limits of source repositories such as GitHub.
When it reads an archive, the connector checks the first two bytes of the file for the gzip signature, so archives
written as plain JSON (by earlier releases, by hand or by scripts) can still be loaded.

To look at the JSON inside an archive, decompress it to standard output:

```bash
gunzip -c content-packs/CoreContentPack.omarchive | jq .
```


----
Return to [open-metadata-archive-connectors](..).

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.
