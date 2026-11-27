"""Reject a JAR that refers to SRG members instead of Forge 1.21.1 runtime names."""
from pathlib import Path
import re
import subprocess
import sys
from tempfile import TemporaryDirectory
from zipfile import ZipFile


def verify(jar):
    with ZipFile(jar) as archive:
        classes = sorted(name for name in archive.namelist()
                         if name.startswith("dev/vicecity/") and name.endswith(".class"))
        if "dev/vicecity/ViceCity.class" not in classes:
            raise SystemExit("The JAR is missing the Vice City entry point.")
        with TemporaryDirectory() as temporary:
            paths = [archive.extract(name, temporary) for name in classes]
            result = subprocess.run(["javap", "-verbose", *paths], capture_output=True, text=True)
    if result.returncode:
        raise SystemExit(f"javap could not inspect the JAR: {result.stderr.strip()}")
    output = result.stdout
    if "net/minecraft/core/registries/Registries.f_256858_:" in output:
        raise SystemExit("Unsupported SRG reference in production JAR: Registries.f_256858_")
    srg = sorted(set(re.findall(r"// (net/minecraft/[\w/$]+\.[fm]_\d+_):", output)))
    if srg:
        raise SystemExit(f"Found {len(srg)} unsupported SRG references, including {', '.join(srg[:5])}.")
    if "net/minecraft/core/registries/Registries.DIMENSION:" not in output:
        raise SystemExit("The JAR does not use the expected Mojang-mapped dimension key.")
    print(f"Verified Mojang mappings in {len(classes)} Vice City class files.")


if __name__ == "__main__":
    verify(Path(sys.argv[1]))
