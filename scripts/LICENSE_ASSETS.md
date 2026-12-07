# Runtime license asset maintenance

Run in the prepared Linux project environment:
./gradlew -I scripts/licenses.init.gradle exportRuntimeLicenses --console=plain

The task exports resolved debugRuntimeClasspath artifacts and cached POM license metadata, plus LICENSE/NOTICE entries in the distributed archives, to app/build/runtime-artifacts.json and app/build/runtime-license-metadata.json. These files contain local artifact paths and stay in build outputs, outside packaged assets.

The reviewed app/src/main/assets/open-source-libraries.json contains 59 runtime coordinates for build16, POM license names/URLs and relevant distributed notices. All primary POM licenses are Apache2; listenablefuture1.0 has no cached POM license and was verified from upstream Guava source. OkHttp includes a Public Suffix List MPL2 notice; retain its text, source link and MPL2 full text. Apache2 and MPL2 texts were obtained from their official sites and bundled for offline display.

When changing dependencies, regenerate the metadata and reconcile every new/removed/versioned entry and archive notice with the asset catalog. Do not infer a license from a group name. Update bundled texts/notices as required and check catalog coordinates against resolved runtime artifacts. This task does not automatically overwrite reviewed source assets.

Network expansion: runtime catalog reconciled to 70 coordinates, including Commons Net/IO, SMBJ/SSHJ/ASN-One (Apache 2), mbassador and SLF4J (MIT), and Bouncy Castle license. Non-Apache full texts are displayed from each entry; distributed LICENSE/NOTICE text is retained in the asset catalog. Class files matching NOTICE-like names are excluded from text extraction.
