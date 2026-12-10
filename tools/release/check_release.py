"""Guards for the Play Store release build. Run after `gradlew assembleRelease bundleRelease`.

 - the release build must not carry the free test unlock (it is for debug and preview builds only)
 - the bundle's base module must stay well under Google Play's 200 MB limit; past that, the photo
   pack has to move to Play Asset Delivery (see docs/release-checklist.md)
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
LIMIT_MB = 180  # Play's base-module limit is 200 MB; warn early.


def main() -> int:
    bad = 0
    config = ROOT / "app/build/generated/source/buildConfig/release/com/grabprep/app/BuildConfig.java"
    if not config.exists():
        print(f"FAIL: {config} not found; run assembleRelease first")
        bad += 1
    elif not re.search(r"TEST_UNLOCK\s*=\s*false;", config.read_text(encoding="utf-8")):
        print("FAIL: the release build has TEST_UNLOCK on; anyone could unlock the app for free")
        bad += 1
    else:
        print("ok: release build has no test unlock")

    bundles = list((ROOT / "app/build/outputs/bundle/release").glob("*.aab"))
    if not bundles:
        print("FAIL: no release bundle (.aab); run bundleRelease first")
        bad += 1
    else:
        mb = bundles[0].stat().st_size / 1_000_000
        if mb > LIMIT_MB:
            print(f"FAIL: bundle is {mb:.0f} MB, over the {LIMIT_MB} MB guard (Play limit 200 MB)")
            bad += 1
        else:
            print(f"ok: bundle is {mb:.0f} MB (guard {LIMIT_MB} MB)")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
