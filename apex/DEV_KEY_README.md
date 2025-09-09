# Public development signing key

`com.rockchip.fwkservices.pem`, `.pk8`, `.x509.pem` and `.avbpubkey` in this directory are a
**publicly released development key set**. They are published on purpose, in the same way AOSP
publishes its test keys, so that this tree can be built without access to any private key.

* Anyone can sign an apex with these keys. Do **not** trust them on a production device.
* For production, generate your own key set (see `gen_dev_key.sh` in the release tooling, or AOSP's
  `development/tools/make_key` + `external/avb/avbtool.py extract_public_key`), replace the four files
  with the same names, and rebuild.
* The vendor's original signing keys are not part of this repository.
