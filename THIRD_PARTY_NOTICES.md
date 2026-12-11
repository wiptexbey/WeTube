# Third-party infrastructure

Project-owned source code is licensed under GPL-3.0-only; see LICENSE.

The Gradle Wrapper scripts and gradle/wrapper/gradle-wrapper.jar are unmodified
Gradle infrastructure from the official Gradle release repository:
https://github.com/gradle/gradle

They retain their upstream Apache License 2.0 notices and are distributed under
that license; the full text is included in LICENSES/Apache-2.0.txt.

The wrapper JAR SHA-256 was checked against the official Gradle versions service.
The full GPL license text was obtained from the SPDX license-list-data project:
https://github.com/spdx/license-list-data/blob/main/text/GPL-3.0-only.txt

Dependencies are resolved from official repositories and keep their own licenses.
Downloaded build tools and temporary verification files under .scaffold are not
part of the application or source delivery. No application code was copied from
other clients or the proprietary APK.

## Runtime extractor

NewPipeExtractor v0.27.1 is linked as a GPL-3.0-or-later library dependency:
https://github.com/TeamNewPipe/NewPipeExtractor/tree/v0.27.1
Copyright and source notices remain with its upstream authors. Its GPL terms
are compatible with this project's GPL-3.0-only license; see LICENSE.
No upstream application UI code was copied. This artifact includes transitive
dependencies such as Rhino, jsoup, nanojson and protobuf-javalite, which retain
their upstream licenses. AndroidX Media3 is used under Apache-2.0.
The selected artifact and transitive versions are recorded by Gradle resolution.
Before distributing binaries, include the required notices and corresponding
source for the exact artifacts, including any local modifications (none here).

## MP3 encoder

WeTube uses the unmodified jump3r 1.0.5 LAME port under LGPL-2.1.
The upstream POM, sources and source artifact are available from Maven Central:
https://repo.maven.apache.org/maven2/de/sciss/jump3r/1.0.5/

## Optional GmsCore release attachment

The WeTube v1.0 release also offers an unchanged copy of the standard
ReVanced GmsCore v0.3.13.2.250932 APK as a convenience download. It is a separate
application, not bundled into WeTube and not maintained by this project.
Its upstream Apache-2.0 license is attached as GmsCore-LICENSE.txt.

Official release: https://github.com/ReVanced/GmsCore/releases/tag/v0.3.13.2.250932
Corresponding source and notices: https://github.com/ReVanced/GmsCore/tree/v0.3.13.2.250932
APK SHA-256: 62119f040d629a9cd3225f280649a464936730c6466cafb5b9dd5ded14269a65
