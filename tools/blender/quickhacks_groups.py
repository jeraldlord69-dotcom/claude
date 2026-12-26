"""Which group every quickhack belongs to, read from Hack.java."""
import os, re
GROUPS = {n.lower(): g.lower() for n, g in re.findall(r"([A-Z_]+)\(Group\.([A-Z]+), \d", open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../src/main/java/com/chromeneon/cyberware/Hack.java")).read())}
