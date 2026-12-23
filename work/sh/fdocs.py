from scan import *
import subprocess
z=next(pathlib.Path('../b/mods').glob('forestry-*.jar'))
for n,b in read_original(z).items():
 if n.endswith(('/IndividualBuilder.class','/Individual.class','/Bee.class','/BeeRoot.class','/TileApiary.class','/TileBeeHousingBase.class','/IndividualRoot.class','/ItemBeeGE.class','/BeekeepingLogic.class','/IndividualLiving.class','/BeeHousing.class','/ItemSpecies.class','/IndividualHelper.class')):
  fn=pathlib.Path('fdocs')/n
  fn.parent.mkdir(exist_ok=True,parents=True);fn.write_bytes(b)
  subprocess.run([r'E:\All_Java\JDK_21\bin\java.exe','-jar','../cfr.jar',str(fn),'--outputdir','fdocs','--silent','true'])
