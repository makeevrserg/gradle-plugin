## Convention Module

The `convention` module provides a suite of Gradle plugins for standard build configurations across Kotlin, Java, Android, JavaScript, and Minecraft projects.

> See also: [Property Module](property.md) for details on the property system used by these plugins.

---

## Properties

Most plugins read configuration from `gradle.properties` using the `klibs.` prefix. Below is a complete list of properties used by the convention plugins.

### Java properties

```properties
klibs.java.source=8
klibs.java.target=11
klibs.java.ktarget=11
```

### Project properties

```properties
klibs.project.name=MyProject
klibs.project.group=com.example.project
klibs.project.version.string=0.0.1-SNAPSHOT
klibs.project.version.code=1
klibs.project.description=This is my template project!
klibs.project.url=https://www.yourwebsite.com
# Split by [,] symbol. Format: id|name|email
klibs.project.developers=makeevrserg|Makeev Roman|makeevrserg@gmail.com
```

### Publish properties

```properties
klibs.publish.name=MyProject
klibs.publish.description=My publish project description
klibs.publish.repo.org=Your-Organization
klibs.publish.repo.name=YourRepoName
klibs.publish.license=Apache-2.0
klibs.publish.groupId=io.github.yourname
klibs.publish.automaticRelease=true
# Optional. Split by [,] symbol. Names are letters and digits only. Default: mavenCentral
klibs.publish.repositories=mavenCentral,reposilite
# Required for every repository except mavenCentral
klibs.publish.repositories.reposilite.url=https://reposilite.example.com/releases
# Optional. Used for -SNAPSHOT versions. Default: url
klibs.publish.repositories.reposilite.snapshotUrl=https://reposilite.example.com/snapshots
```

### Android properties

```properties
klibs.android.sdk.compile=36
klibs.android.sdk.min=24
klibs.android.sdk.target=36
klibs.android.kotlinCompilerExtensionVersion=1.5.1
```

### Secret properties (local.properties or environment)

```properties
klibs.KEY_PASSWORD=MY_PASSWORD
klibs.KEY_ALIAS=MY_ALIAS
klibs.STORE_PASSWORD=MY_STORE_PASSWORD
```

> For CI/CD environment variables, replace `.` with `_` (e.g. `klibs_KEY_PASSWORD`).

### Getting pre-defined property models

```kotlin
// JInfo - Java version configuration
val jinfo = project.requireJinfo
// jinfo.jsource: JavaVersion, jinfo.jtarget: JavaVersion, jinfo.ktarget: JvmTarget

// ProjectInfo - Project metadata
val projectInfo = project.requireProjectInfo
// projectInfo.name, .group, .versionString, .description, .url, .developersList

// PublishInfo - Publication metadata
val publishInfo = project.requirePublishInfo
// publishInfo.libraryName, .description, .gitHubOrganization, .gitHubName, .license, .publishGroupId, .automaticRelease
// publishInfo.gitHubUrl, .sshUrl (derived)

// PublishRepository - Repositories to publish to
val publishRepositories = project.requirePublishRepositories
// PublishRepository.MavenCentral or PublishRepository.Maven: .name, .url, .snapshotUrl

// AndroidSdkInfo - Android SDK versions
val androidSdkInfo = project.requireAndroidSdkInfo
// androidSdkInfo.compile, .min, .target

// Version code
val versionCode: Int = project.requireVersionCode

// Hierarchy group - auto-generated namespace from module path
val namespace: String = project.hierarchyGroup
// e.g. :components:core:resource -> "com.example.components.core.resource"
```

---

## Plugins

### Detekt and Linter

The Detekt plugin and the architecture Linter plugin live in
[rules-architecture](https://github.com/Astra-Interactive/rules-architecture) since its 0.3.0 release, in the
`ru.astrainteractive.klibs.rules:gradle-plugin` artifact:

| Was                                      | Is                                              |
|------------------------------------------|-------------------------------------------------|
| `ru.astrainteractive.gradleplugin.detekt` | `ru.astrainteractive.klibs.rules.gradle.detekt` |
| `ru.astrainteractive.gradleplugin.linter` | `ru.astrainteractive.klibs.rules.gradle.linter` |

The detekt JVM target no longer comes from `klibs.java.target`: it is the Kotlin JVM target of the project.

---

### Dokka

**ID:** `ru.astrainteractive.gradleplugin.dokka`

Applied by every project that should be documented - the aggregating one included. Dokka has no
separate root mode, so there is a single plugin.

```kotlin
plugins {
    alias(libs.plugins.klibs.gradle.dokka)
}
```

- Applies the `org.jetbrains.dokka` plugin
- Sets module name from `project.name` and module version from `klibs.project.version.string`
- Sets `jdkVersion` from `klibs.java.target`
- Includes the project's `README.md` when present
- Documents public declarations only, skipping empty packages

#### Multi-module documentation

Each module applies the plugin itself, and the aggregating project lists the modules in its `dokka`
dependency scope. Nothing is applied to another project, which is what `org.gradle.isolated-projects`
requires.

Root `build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.klibs.gradle.dokka)
}

dependencies {
    dokka(projects.core)
    dokka(projects.coreBukkit)
}
```

Every aggregated module's `build.gradle.kts`:

```kotlin
plugins {
    id("ru.astrainteractive.gradleplugin.dokka")
}
```

> In the modules request the plugin with `id(...)` and no version: the root project already put it
> on the build script classpath, and asking for a version there fails plugin resolution.

Run `./gradlew dokkaGenerate` in the aggregating project to build the combined documentation.

---

### Java Version

**ID:** `ru.astrainteractive.gradleplugin.java.version`

Configures Java source/target compatibility and Kotlin JVM target.

```kotlin
plugins {
    alias(libs.plugins.klibs.gradle.java.version)
}
```

- Sets `JavaPluginExtension.sourceCompatibility` from `klibs.java.source`
- Sets `JavaPluginExtension.targetCompatibility` from `klibs.java.target`
- Configures all `KotlinCompile` tasks JVM target from `klibs.java.ktarget`
- Sets `JavaPluginExtension.toolchain.languageVersion` from `klibs.java.target` only when `klibs.java.use_toolchain=true` (default `false`): a toolchain request makes Gradle provision a JDK, which needs a toolchain repository in `settings.gradle.kts`

---

### Java UTF-8

**ID:** `ru.astrainteractive.gradleplugin.java.utf8`

Sets UTF-8 encoding for all Java compilation tasks.

```kotlin
plugins {
    alias(libs.plugins.klibs.gradle.java.utf8)
}
```

- Sets `options.encoding = "UTF-8"` for all `JavaCompile` tasks

---

### Module Info

**ID:** `ru.astrainteractive.gradleplugin.rootinfo`

Applies project group, version, and description from properties.

```kotlin
plugins {
    alias(libs.plugins.klibs.gradle.rootinfo)
}
```

- Sets `project.group` from `klibs.project.group`
- Sets `project.version` from `klibs.project.version.string`
- Sets `project.description` from `klibs.project.description`
- Warns if applied to a non-root project

---

### Publication

**ID:** `ru.astrainteractive.gradleplugin.publication`

Configures publication to Maven Central and other Maven repositories via [Vanniktech Maven Publish](https://github.com/vanniktech/gradle-maven-publish-plugin).

```kotlin
plugins {
    alias(libs.plugins.klibs.gradle.publication)
}
```

- Applies `com.vanniktech.maven.publish` plugin
- Configures `publishToMavenCentral(automaticRelease = true)` when `klibs.publish.repositories` is absent or lists `mavenCentral`
- Adds a Maven repository for every other name in `klibs.publish.repositories`
- Sets coordinates from `klibs.publish.groupId`, `project.name`, `klibs.project.version.string`
- Signs all publications, for every listed repository, when `mavenCentralUsername` is present
- Generates full POM (name, description, URL, license, developers, SCM) from project and publish properties

Required secret properties in `local.properties`:

```properties
OSSRH_USERNAME=your_username
OSSRH_PASSWORD=your_password
SIGNING_KEY=your_signing_key
SIGNING_KEY_ID=your_key_id
SIGNING_PASSWORD=your_signing_password
```

#### Other repositories

Reposilite instead of Maven Central, `gradle.properties` of the project:

```properties
klibs.publish.repositories=reposilite
klibs.publish.repositories.reposilite.url=https://reposilite.example.com/releases
klibs.publish.repositories.reposilite.snapshotUrl=https://reposilite.example.com/snapshots
```

Every listed repository except `mavenCentral` and `file:` URLs requires credentials: Gradle's own `<name>Username` and
`<name>Password`, in `~/.gradle/gradle.properties`:

```properties
reposiliteUsername=your_username
reposilitePassword=your_password
```

> For CI/CD, set `ORG_GRADLE_PROJECT_<name>Username` and `ORG_GRADLE_PROJECT_<name>Password`.

| Repositories   | Task                                              |
|----------------|---------------------------------------------------|
| `mavenCentral` | `publishAndReleaseToMavenCentral`                 |
| `reposilite`   | `publishAllPublicationsToReposiliteRepository`    |
| all listed     | `publish`                                         |

`publish` needs the credentials of all listed repositories.

The build fails when a listed repository has no `url`, when its name has a character other than letters and digits
(`githubPackages`, not `github-packages`), when the list is empty, or when `mavenCentral` is written in another letter
case.

#### Snapshots

`klibs.project.version.string` ending with `-SNAPSHOT` is a snapshot. Any other version with the word in any letter case
(`1.0.0-snapshot`, `1.0.0-SNAPSHOT-1`) fails the build: some or all tools would treat it as a release.

| Repository     | Where a snapshot goes                                                                       |
|----------------|---------------------------------------------------------------------------------------------|
| `mavenCentral` | `https://central.sonatype.com/repository/maven-snapshots/`, enabled per namespace in the Portal |
| any other      | `snapshotUrl`, or `url` when it is absent                                                   |

The tasks are the same as for a release. A snapshot does not have to be signed.

> For CI/CD, write the snapshot version into `local.properties` in the root directory: it wins over `gradle.properties`.
> `-Pklibs.project.version.string` is ignored while the key is in `gradle.properties`, so the version from the file is
> published. A module with its own `local.properties` or `gradle.properties` reads that file instead of the root one.

A project that uses the snapshot adds the repository:

```kotlin
repositories {
    maven("https://reposilite.example.com/snapshots") {
        mavenContent { snapshotsOnly() }
    }
}
```

---

### Kobweb Resources

**ID:** `ru.astrainteractive.gradleplugin.js.kobweb.resources`

Manages JavaScript resources copying for [Kobweb](https://kobweb.varabyte.com/) applications.

```kotlin
plugins {
    alias(libs.plugins.klibs.gradle.js.kobweb.resources)
}

jsResources {
    projectsPaths = listOf(":shared", ":frontend")
}
```

- Creates `jsResources` extension with `projectsPaths` configuration
- Registers `copyJsResources` task copying from `src/jsMain/resources/public` of referenced projects
- Wires Kobweb tasks (`KobwebStartTask`, `KobwebGenerateSiteIndexTask`, etc.) to depend on `copyJsResources`

---

### Webpack No Source Maps

**ID:** `ru.astrainteractive.gradleplugin.js.webpack.nosourcemaps`

Disables source maps in Kotlin/JS Webpack builds.

```kotlin
plugins {
    alias(libs.plugins.klibs.gradle.js.webpack.nosourcemaps)
}
```

- Sets `sourceMaps = false` for all `KotlinWebpack` tasks

---

> For Minecraft-specific plugins (`minecraft.platform`, `minecraft.resource.processor`), see [Minecraft Plugins](minecraft.md).

---

## Tasks

### SecretFileTask

A custom task that decodes a Base64 string into a file. Useful for secrets like `keystore.jks` or `google-services.json` in CI/CD.

```kotlin
tasks.register<SecretFileTask>("generateKeystore") {
    targetFile.set(file("keystore.jks"))
    base64.set(secretProperty("KEYSTORE_BASE64").requireString)
}
```

For custom property access, `PropertyValue` extensions, and caching details, see [Property Module](property.md).
