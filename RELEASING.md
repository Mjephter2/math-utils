# Releasing math-utils to Maven Central

Releases go to Maven Central through the Sonatype **Central Portal** (https://central.sonatype.com).
The `release` Maven profile builds the sources and Javadoc jars, signs every file with
**GPG** (GNU Privacy Guard), and uploads the bundle with Sonatype's `central-publishing-maven-plugin`.

The steps under "One-time setup" need the owner's own accounts and keys, so they can't be automated.

## One-time setup

### 1. Claim the `io.github.mjephter2` namespace

1. Go to https://central.sonatype.com and choose **Sign in**, then **Continue with GitHub**,
   using the `Mjephter2` GitHub account.
2. Signing in with GitHub verifies the `io.github.mjephter2` namespace automatically.
   Check it shows as *Verified* under **View Namespaces**.
   (If it isn't listed, add it there and follow the instructions, which ask you to create a
   temporary public repository with a given name to prove ownership.)

### 2. Generate a Central Portal user token

1. In the Central Portal, open your account menu and choose **View Account**, then **Generate User Token**.
2. It shows a *username* and *password* pair. These are **not** your login; keep them for step 4.

### 3. Create a GPG signing key

Maven Central requires every file to be signed.

```bash
gpg --full-generate-key          # choose the default (ECC / ed25519 or RSA 4096), set a strong passphrase
gpg --list-secret-keys --keyid-format=long   # note the long key ID
gpg --keyserver keyserver.ubuntu.com --send-keys <KEY_ID>
gpg --keyserver keys.openpgp.org     --send-keys <KEY_ID>   # keys.openpgp.org also emails you to confirm
```

Central checks signatures against these public keyservers, so publishing the public key is required.
Keep a backup of the private key and its revocation certificate somewhere safe.

### 4. Add GitHub repository secrets

In the repository's **Settings → Secrets and variables → Actions**, add:

| Secret | Value |
| --- | --- |
| `CENTRAL_USERNAME` | token username from step 2 |
| `CENTRAL_TOKEN` | token password from step 2 |
| `GPG_PRIVATE_KEY` | output of `gpg --armor --export-secret-keys <KEY_ID>` |
| `GPG_PASSPHRASE` | the key's passphrase |

## One-time setup: manual approval before each release

The **CI/CD Pipeline** workflow (`.github/workflows/pipeline.yml`) runs its publish job in a
GitHub environment called `maven-central`. To make every release wait for your approval:

1. Open **Settings → Environments** and select `maven-central` (or press **New environment** and name it that).
2. Tick **Required reviewers**, add yourself, and press **Save protection rules**.
3. Optionally, under **Deployment branches and tags**, choose **Selected branches and tags** and add the tag rule `v*`.

Without a required reviewer the publish job starts as soon as the build passes.

## Publishing a release

1. Make sure `main` is green.
2. Create a GitHub release with a new tag like `v0.2.0` (or push the tag yourself).
   The pipeline runs **build** (all tests and the coverage gate), then **Publish to Maven Central**,
   which waits for your approval on the run's page. It sets the project version from the tag
   (`v0.2.0` → `0.2.0`), builds, signs and uploads it.
   You can also start the pipeline by hand from the Actions tab and type the version.
3. The upload is validated but **not** published automatically (`autoPublish=false`).
   Open https://central.sonatype.com/publishing/deployments, check the deployment, and press **Publish**.
   Releases on Central are permanent: a version can never be changed or deleted.
4. It usually appears on https://central.sonatype.com within about 30 minutes, and in search a bit later.

Once you trust the pipeline, you can set `<autoPublish>true</autoPublish>` in `pom.xml`.

## API compatibility check

Every build compares the new jar with a published release, set by `japicmp.baseline.version` in
`pom.xml`, using japicmp (Java API Compatibility). It fails if a public or protected class, method
or field in an exported package was removed or changed in a way that breaks code written or
compiled against that release. The `internal` package is not checked. The report is in
`target/japicmp/api-compatibility.html`, and CI keeps it as the `api-compatibility-report` artifact.

- **Minor and patch releases** (1.1.0, 1.0.1): leave the baseline at `1.0.0`. Adding classes, methods
  and default methods passes; removing or changing them fails.
- **Breaking changes** wait for the next major release (2.0.0). When that work starts, add
  `<japicmp.skip>true</japicmp.skip>` to the `pom.xml` properties. Once 2.0.0 is published, set
  `japicmp.baseline.version` to `2.0.0` and remove the skip, so 2.x is checked against 2.0.0.

## Publishing from your own machine (optional)

Add the token to `~/.m2/settings.xml`:

```xml
<settings>
  <servers>
    <server>
      <id>central</id>
      <username>TOKEN_USERNAME</username>
      <password>TOKEN_PASSWORD</password>
    </server>
  </servers>
</settings>
```

Then:

```bash
mvn versions:set -DnewVersion=0.1.0 -DgenerateBackupPoms=false
MAVEN_GPG_PASSPHRASE='your passphrase' mvn -P release deploy
```

To check signing and packaging without uploading anything: `mvn -P release verify`.
