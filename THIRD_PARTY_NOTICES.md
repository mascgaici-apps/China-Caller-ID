# Third-party data notices

## Mainland China phone-prefix data

- Project: [jieeit/phone](https://github.com/jieeit/phone)
- License: MIT
- Source revision pinned by the build script: `62ad757490c8cd71d7456101bf7ea2629ca62f13`
- Upstream describes a 2026-10-22 dataset with 522,410 prefix records.
- The CI build downloads the upstream `src/data/phone.dat` and converts it into the app's bundled CSV asset.
- Prefix data is approximate. Mobile number portability means the original assigned operator may differ from the caller's current operator. It is not an identity or subscriber verification service.

The upstream MIT license and copyright notice must be preserved when redistributing the upstream data. See the upstream repository for the complete license text.
