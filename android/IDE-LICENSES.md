# Androide PY — editor licenses and rebuild notes

## Sora Editor 0.23.6

The application uses the unmodified Maven artifacts `io.github.Rosemoe.sora-editor:editor:0.23.6` and `io.github.Rosemoe.sora-editor:language-textmate:0.23.6`. Sora is LGPL-2.1-or-later. The TextMate integration includes components with their own EPL-2.0/MIT notices; the relevant license texts are bundled under `app/src/main/assets/ide/licenses/`.

The upstream source corresponding to Sora 0.23.6 is available in the My-CT R4 source archive:
https://github.com/Samuel-Francisco-AS/My-CT/releases/tag/myct-r4-v0.6.5-rc1

Upstream source commit recorded by the reference project: `b1777d0d465b42515739ffe529b4ec1634ac2175`.

## Python grammar

MagicPython 1.1.1 is used as a TextMate grammar, pinned to commit `7d0f2b22a5ad8fccbd7341bc7b7a715169283044` from https://github.com/MagicStack/MagicPython. It is licensed under MIT. Its license and component manifest are bundled with the grammar.

## Build and modification path

The app adapter is isolated in `SoraPythonEditor.kt`; grammar/theme loading is isolated in `SoraPythonLanguages.kt`. The editor can be replaced without changing persistence or execution contracts. The source archive and this repository's Gradle files provide the reconstruction path. Capture the exact resolved dependency graph from `:app:dependencies --configuration debugRuntimeClasspath` before public distribution.

The Sora dependency is dynamically linked as Android AAR artifacts. Preserve the LGPL license, copyright notices, corresponding source availability and the practical ability to modify/rebuild the LGPL component in accordance with the applicable license. Do not represent Sora as being under the Androide PY project license.

This record is technical provenance, not legal advice.
