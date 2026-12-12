# Third-party data notices

## Mainland China phone-prefix data

- Project: [jieeit/phone](https://github.com/jieeit/phone)
- License: MIT
- Source revision pinned by the build script: `62ad757490c8cd71d7456101bf7ea2629ca62f13`
- Upstream describes a 2026-10-22 dataset with 522,410 prefix records.
- CI downloads the upstream `src/data/phone.dat` and converts it into the app's bundled CSV asset.
- Prefix data is approximate. Mobile number portability means the originally assigned operator may differ from the caller's current operator. This is not identity or subscriber verification.

### Upstream MIT License

Copyright (c) 2026 Jieeit

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
