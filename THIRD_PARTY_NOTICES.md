# Third-party notices

## LibreDWG

ICAD Reader includes LibreDWG as a Git submodule at `app/src/main/cpp/libredwg`.
LibreDWG is a free DWG/DXF reader/writer library distributed under GNU GPL version 3 or later.
Source: https://github.com/LibreDWG/libredwg
The pinned submodule revision is recorded in the Git tree and can be initialized with:
`git submodule update --init --recursive`.

## CleanCAD Viewer DWG rendering implementation

The DWG-to-native-buffer serializer, JNI bridge, Kotlin drawing model, decoder and Canvas renderer in this repository are adapted from the public CleanCAD Viewer project:
https://github.com/june690602-blip/opendwg

CleanCAD Viewer is distributed under GPL-3.0. The original copyright and license headers in individual source files are retained where present. ICAD Reader is a modified work; modifications and branding are maintained separately.

## Distribution

Because the application links LibreDWG and includes GPL-3.0 CleanCAD-derived code, distribution of binaries must comply with GPL-3.0, including providing the corresponding source code and license notices. This project is intended to remain GPL-3.0 compatible. This notice is informational, not legal advice.
