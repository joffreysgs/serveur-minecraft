// Ajoute l'icône et le nom affiché dans Windows à un .exe.
import {readFileSync, writeFileSync} from 'node:fs';
import * as R from 'resedit';
const [exe, nom] = process.argv.slice(2);
const pe = R.NtExecutable.from(readFileSync(exe)), res = R.NtExecutableResource.from(pe);
const ico = R.Data.IconFile.from(readFileSync(new URL('icone.ico', import.meta.url)));
R.Resource.IconGroupEntry.replaceIconsForResource(res.entries, 1, 1033, ico.icons.map(i => i.data));
const v = R.Resource.VersionInfo.createEmpty();
v.setFileVersion(1, 0, 0, 0, 1036);
v.setStringValues({lang: 1036, codepage: 1200}, {FileDescription: nom, ProductName: nom});
v.outputToResourceEntries(res.entries);
res.outputResource(pe);
writeFileSync(exe, Buffer.from(pe.generate()));
