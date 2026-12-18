# DCS Builder Images

Dockerfiles for the container images that DCS CI builds inside (see `.github/workflows/build.yml`). They are built and published to GHCR by `.github/workflows/build-images.yml`.

| Directory | Base image | Published as |
|-----------|------------|--------------|
| `rocky/`  | `rockylinux:9` | `ghcr.io/nasa-ammos/dcs/builder-rocky:<tag>` |
| `ubuntu/` | `ubuntu:22.04` | `ghcr.io/nasa-ammos/dcs/builder-ubuntu:<tag>` |

The directory name is the distro name used in the image name. It intentionally has no version; the base image version lives only in the `FROM` line of each Dockerfile.

Both images carry the same toolchain: JDK 21, cmake, git, maven, libcurl/mariadb/ffi/gpg-error dev libraries, libgcrypt and SWIG built from source (pinned SHA-256 checksums), and pinned pip packages (cffi, invoke, pycryptodome). Versions are `ARG`s at the top of each Dockerfile; keep them in sync across both. Base images are pinned by digest. `JAVA_HOME` differs per distro (`/usr/lib/jvm/java-21-openjdk` on Rocky, `/usr/lib/jvm/java-21-openjdk-amd64` on Ubuntu).

## Publishing a new version of an existing image

1. Edit the Dockerfile(s) under `.github/build-images/<distro>/`. To update a base image, change the `FROM` line and its digest, for example with `docker buildx imagetools inspect rockylinux:9`.
2. Test locally (CI images are `linux/amd64`):
   ```bash
   docker build --platform linux/amd64 -t test .github/build-images/rocky
   ```
3. Open a PR. Changes under `.github/build-images/**` trigger the "Build Images" workflow in build-only mode: it builds every image but does not log in or push.
4. After the PR merges, push a tag of the form `build-image-<version>`. Dates are the convention:
   ```bash
   git tag build-image-2026.12.17
   git push origin build-image-2026.12.17
   ```
   The workflow builds each distro and pushes `ghcr.io/nasa-ammos/dcs/builder-<distro>:2026.12.17` (the tag with the `build-image-` prefix removed). The workflow can also be started manually from the Actions tab (`workflow_dispatch`), which tags the images with the current UTC date.
5. Update the `image:` lines in `.github/workflows/build.yml` to the new tag, in a PR. Do this only after the images exist, otherwise CI cannot pull them.

Tags are immutable by convention. Do not re-push an existing tag to change an image; publish a new one.

## Adding a new distro

1. Create `.github/build-images/<name>/Dockerfile`. Use a name without a version, for example `debian`.
2. Add `<name>` to the `matrix.distro` list in `.github/workflows/build-images.yml`.
3. Add a job to `.github/workflows/build.yml` that uses `ghcr.io/nasa-ammos/dcs/builder-<name>:<tag>`.
4. Publish as above, then complete the package access setup below for the new package.

## Package access

The packages are private. They are published with the workflow's `GITHUB_TOKEN`, and the Dockerfiles deliberately do **not** set `org.opencontainers.image.source`. That label links a package to this public repository, which made the packages public, and they could not be switched back to private. Do not add it.

Because the packages are not linked to the repository, after the first publish of a new package (a package administrator does this once, in the package's *Settings*):

- Confirm the visibility is **Private**.
- Under *Manage Actions access*, add `NASA-AMMOS/DCS`. Read is enough for `build.yml`; Write is needed for the "Build Images" workflow to push later tags.

`build.yml` pulls the images with `credentials:` using `GITHUB_TOKEN`, and has `permissions: packages: read`. Pull requests from forks do not get access to private packages, so fork PRs cannot use these images.

## Troubleshooting

- **"denied" or "not found" when pushing:** the repository is missing Write under the package's *Manage Actions access*.
- **"denied", "unauthorized" or "manifest unknown" when CI pulls:** the repository is missing Read there, or the tag does not exist.
- **Rocky pip failures:** Rocky 9 ships Python 3.9, so cffi is capped at 2.0.0 (cffi 2.1+ needs Python 3.10+).
