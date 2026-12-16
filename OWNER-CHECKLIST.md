# Owner checklist: Maven Central for earth.exponential:exponentialcms-client-scala

The release workflow (`.github/workflows/release.yml`) turns every tag `v<version>` on `main` into a GitHub release
with the jars attached, then signs, uploads and releases `earth.exponential:exponentialcms-client-scala_3` and
`_2.13` through the Central Portal. It never publishes a version that is on Maven Central already.

**State (2026-12-16): nothing is waiting for the owner.** The namespace `earth.exponential` is verified in the Central
Portal (the Kotlin client publishes there), and this repository has what the job needs:

- [x] the variable `MAVEN_CENTRAL_NAMESPACE_VERIFIED=true`;
- [x] the secrets `MAVEN_CENTRAL_USERNAME` and `MAVEN_CENTRAL_PASSWORD` (the user token of central.sonatype.com, kept
  root-only in `/root/.config/maven-central/exponential-user-token.properties` on the servers);
- [x] the secrets `SIGNING_KEY` and `SIGNING_KEY_PASSWORD` (the release signing key, kept root-only under
  `/root/.config/maven-central/`).

## When the token or the key changes

Set the secrets again from the root-only files, by piping, never by printing them:

```sh
sed -n 's/^username=//p' /root/.config/maven-central/exponential-user-token.properties | tr -d '\n' \
  | gh secret set MAVEN_CENTRAL_USERNAME -R se7enxweb/exponentialcms-client-scala
sed -n 's/^password=//p' /root/.config/maven-central/exponential-user-token.properties | tr -d '\n' \
  | gh secret set MAVEN_CENTRAL_PASSWORD -R se7enxweb/exponentialcms-client-scala
gh secret set SIGNING_KEY -R se7enxweb/exponentialcms-client-scala < /root/.config/maven-central/signing-key-private.asc
tr -d '\n' < /root/.config/maven-central/signing-key-passphrase \
  | gh secret set SIGNING_KEY_PASSWORD -R se7enxweb/exponentialcms-client-scala
```

A release that ran before the secrets were set is published by hand: Actions, **Release**, **Run workflow**, tag
`v<version>`. The GitHub job sees the release exists and leaves it unchanged.

## Release

1. Choose the version from what is published, never from memory: `git fetch --tags && git tag -l 'v*'
   --sort=version:refname | tail -5`, `gh release list`, and
   <https://repo1.maven.org/maven2/earth/exponential/exponentialcms-client-scala_3/>. The last position counts on
   (0.0.9, 0.0.10).
2. Set `VERSION`, run `scripts/generate.sh` (the client knows its version), add the `## <version>` section to
   `CHANGELOG.md`, commit to `main`, wait for green CI.
3. Push the tag `v<version>`.
4. A published version is permanent: never delete or move a tag, never replace a release asset. A mistake is fixed by
   the next version.
