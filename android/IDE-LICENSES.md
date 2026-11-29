# Androide PY — editor licenses and rebuild notes

## Sora Editor 0.23.6

The application integrates the unmodified Maven artifacts `io.github.Rosemoe.sora-editor:editor:0.23.6` and `io.github.Rosemoe.sora-editor:language-textmate:0.23.6`. Sora is LGPL-2.1-or-later. The embedded TextMate/TM4E components retain their EPL-2.0/MIT notices; relevant texts are bundled under `app/src/main/assets/ide/licenses/`.

The corresponding source archive for Sora 0.23.6 is available at:
https://github.com/Samuel-Francisco-AS/My-CT/releases/tag/myct-r4-v0.6.5-rc1

Upstream source commit recorded by the reference project: `b1777d0d465b42515739ffe529b4ec1634ac2175`.

## Python grammar

MagicPython 1.1.1 is used as a TextMate grammar, pinned to commit `7d0f2b22a5ad8fccbd7341bc7b7a715169283044` from https://github.com/MagicStack/MagicPython. It is licensed under MIT. The license and component manifest are bundled with the grammar.

## Adapted integration code

`SoraPythonLanguages.kt` is adapted from `android/app/src/main/java/dev/myct/IdeLanguages.kt` in Samuel-Francisco-AS/My-CT, licensed under Apache-2.0. The file is modified to load only the Python grammar and the Androide PY-authored theme. The Apache license text is included at `app/src/main/assets/ide/licenses/MYCT-APACHE-2.0.txt`.

`SoraPythonEditor.kt` is an Androide PY-authored Compose/AndroidView adapter. It keeps Sora behind a project-owned component boundary.

## Build and modification path

The Sora dependency is dynamically linked as Android AAR artifacts. Preserve the LGPL license, copyright notices, corresponding source availability and the practical ability to modify/rebuild the LGPL component in accordance with the applicable license. Capture the exact resolved dependency graph from `:app:dependencies --configuration debugRuntimeClasspath` before public distribution. Do not represent Sora as being under the Androide PY project license.

The source archive and this repository's Gradle files provide the reconstruction path. Before distributing an APK, verify that the source archive corresponds to the exact resolved Sora artifacts and any modifications.

This record is technical provenance, not legal advice.
