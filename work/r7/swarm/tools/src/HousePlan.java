package jurassic.utilities;

import com.wuest.prefab.Prefab;
import com.wuest.prefab.config.EntityPlayerConfiguration;
import com.wuest.prefab.config.ServerModConfiguration;
import com.wuest.prefab.proxy.CommonProxy;
import com.wuest.prefab.proxy.messages.PlayerEntityTagMessage;
import com.wuest.prefab.structures.base.BuildingMethods;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.state.Property;
import net.minecraft.tileentity.SignTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.registries.ForgeRegistries;
import jurassic.utilities.ClassicUtilities.Design;
import jurassic.utilities.ClassicUtilities.Target;
import static jurassic.utilities.ClassicUtilities.Design.*;

/** 使用原版内墙坐标规划，所有写入先汇总，整批检查区块、容器、保护和 Forge 事件。 */
final class HousePlan {
    static final String[] WOOD={"oak","spruce","birch","jungle","acacia","dark_oak"};
    static final String[] STONE={"stone_bricks","bricks","sandstone"};
    static final String[] STEPS={"stone_brick_stairs","brick_stairs","sandstone_stairs"};
    final ServerPlayerEntity player;
    final ServerWorld world;
    final Target target;
    final Design d;
    final Direction front,left,back,right;
    final int width,depth;
    final Map<BlockPos,BlockState> plan=new LinkedHashMap<>();
    final Map<String,BlockState> palette=new HashMap<>();
    final Set<BlockPos> dug=new LinkedHashSet<>();
    final ServerModConfiguration cfg=CommonProxy.proxyConfiguration.serverConfiguration;
    BlockPos chest,furnace,sign,oreChest;
    HousePlan(ServerPlayerEntity p,Target target,Design design){
        this.player=p;this.target=target;this.d=design;world=target.world;
        width=d.width;depth=d.depth;
        front=Direction.func_176731_b(d.front);left=front.func_176735_f();back=front.func_176734_d();right=left.func_176734_d();
    }
    BlockPos at(int x,int h,int z){
        return target.pos.func_177967_a(left,x-width/2-1).func_177967_a(back,z-depth/2-1).func_177982_a(0,h,0);
    }
    @SuppressWarnings({"unchecked","rawtypes"})
    BlockState state(String id){
        return palette.computeIfAbsent(id,s->{
            String[] bits=s.split(" ");
            Block b=Objects.requireNonNull(ForgeRegistries.BLOCKS.getValue(new ResourceLocation("minecraft",bits[0])));
            BlockState state=b.func_176223_P();
            for(int i=1;i<bits.length;i++){
                String[] entry=bits[i].split("=");
                Property property=Objects.requireNonNull(b.func_176194_O().func_185920_a(entry[0]));
                state=state.func_206870_a(property,(Comparable)property.func_185929_b(entry[1]).get());
            }
            return state;
        });
    }
    BlockPos put(int x,int y,int z,String id){
        BlockPos pos=at(x,y,z);
        plan.put(pos,state(id));
        return pos;
    }
    String face(String id,Direction side){return id+" facing="+side.func_176610_l();}
    void outline(){
        int end=width+1,far=depth+1;
        String timber=WOOD[d.wood];
        for(int x=0;x<=end;x++)for(int z=0;z<=far;z++){
            put(x,-1,z,"dirt");
            put(x,0,z,STONE[d.stone]);
            boolean wall=x==0||z==0||x==end||z==far;
            for(int y=1;y<=4;y++)put(x,y,z,wall?timber+"_planks":"air");
            if(d.has(FLAT))put(x,5,z,STONE[d.roof]);
            else{
                int ridge=Math.min(Math.min(x,end-x),Math.min(z,far-z));
                for(int level=0;level<ridge;level++)put(x,5+level,z,"air");
                boolean peak=ridge==Math.min(end,far)/2;
                Direction direction=x==ridge?left:x==end-ridge?right:z==ridge?back:front;
                String block=peak?STONE[d.roof]:face(STEPS[d.roof],direction);
                if(!peak&&(x==ridge||x==end-ridge)&&(z==ridge||z==far-ridge))
                    block+=(x==ridge)==(z==ridge)?" shape=outer_left":" shape=outer_right";
                put(x,5+ridge,z,block);
            }
        }
        String door=face(timber+"_door",front)+" hinge=right";
        put(1,1,0,door+" half=lower");put(1,2,0,door+" half=upper");
        put(1,3,0,"glass_pane "+(d.front%2==0?"east=true west=true":"north=true south=true"));
        put(1,1,1,timber+"_pressure_plate");
        put(2,0,-1,"dirt");
        sign=put(2,1,-1,"oak_sign rotation="+(d.front*4));
        if(d.has(BED)&&cfg.addBed){
            put(width,1,1,face("red_bed",front)+" part=head");
            put(width,1,2,face("red_bed",front)+" part=foot");
        }
        if(d.has(CHEST)&&cfg.addChests){
            put(1,1,depth,face("chest",front)+" type=right");
            chest=put(2,1,depth,face("chest",front)+" type=left");
        }
        if(d.has(BENCH)){
            if(cfg.addCraftingTable)put(width,1,depth,"crafting_table");
            if(cfg.addFurnace)furnace=put(width-1,1,depth,face("furnace",front));
        }
        if(d.has(LIGHT)&&cfg.addTorches){
            int dx=width<9?2:4,dz=depth<9?2:4;
            for(int x=dx;x<=width;x+=dx){
                put(x,2,1,face("wall_torch",back));put(x,2,depth,face("wall_torch",front));
                put(x,2,far+1,face("wall_torch",back));
                if(x>2)put(x,2,-1,face("wall_torch",front));
            }
            for(int z=dz;z<=depth;z+=dz){
                put(1,2,z,face("wall_torch",left));put(width,2,z,face("wall_torch",right));
                put(-1,2,z,face("wall_torch",right));put(end+1,2,z,face("wall_torch",left));
            }
            put(0,2,-1,face("wall_torch",front));
        }
        if(d.has(FARM)&&(world.func_234923_W_()==net.minecraft.world.World.field_234918_g_||cfg.allowWaterInNonOverworldDimensions)){
            for(int x=2;x<=6;x++)for(int z=-5;z<=-3;z++){
                boolean wet=(z==-4&&x>=3&&x<=5);
                put(x,-1,z,"dirt");put(x,0,z,wet?"water":"farmland moisture=7");
                put(x,1,z,wet?"glass":"air");
                if(wet&&d.has(LIGHT)&&cfg.addTorches)put(x,2,z,"torch");
            }
        }
        if(d.has(MINE)&&cfg.addMineshaft&&target.pos.func_177956_o()>15)mine();
    }
    // 梯井通至 Y=11 的小矿室。挖到的普通方块掉落在整批获准后才放入井底箱。
    void mine(){
        int cx=width/2+1,cz=depth,offset=target.pos.func_177956_o();
        for(int h=-1;h>14-offset;h--){
            for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)if(Math.abs(i)+Math.abs(j)==1){
                BlockPos pos=at(cx+i,h,cz+j);
                if(!world.func_175667_e(pos))continue;
                BlockState old=world.func_180495_p(pos);
                if(j==1||old.isAir(world,pos)||!world.func_204610_c(pos).func_206888_e())
                    dug.add(put(cx+i,h,cz+j,"stone"));
            }
            if((-h)%6==0){
                dug.add(put(cx+2,h,cz,"stone"));
                dug.add(put(cx+1,h,cz,face("wall_torch",right)));
            }
        }
        for(int h=10;h<=14;h++)for(int x=-2;x<=2;x++)for(int z=-2;z<=3;z++){
            boolean wall=h==10||h==14||Math.abs(x)==2||z==-2||z==3;
            dug.add(put(cx+x,h-offset,cz+z,wall?"stone":"air"));
        }
        for(int h=11;h<=14;h++)put(cx,h-offset,cz+1,"stone");
        for(int h=11;h<offset;h++)dug.add(put(cx,h-offset,cz,face("ladder",front)));
        put(cx,0,cz,face("oak_trapdoor",front)+" half=top");
        put(cx+1,11-offset,cz+1,"torch");
        put(cx-1,11-offset,cz+1,face("furnace",front));
        if(cfg.includeMineshaftChest)oreChest=put(cx-1,11-offset,cz,face("chest",left));
    }
    boolean permitted(BlockPos pos,BlockState next){
        if(pos.func_177956_o()<0||pos.func_177956_o()>=256||!world.func_175667_e(pos)||
           !world.func_175723_af().func_177746_a(pos)||!world.func_175660_a(player,pos)||
           !player.func_175151_a(pos,Direction.UP,target.item))return false;
        BlockState before=world.func_180495_p(pos);
        // 即使状态完全相同，后续物资填充也会改写容器。先排除已有的方块实体。
        if(before.hasTileEntity()||world.func_175625_s(pos)!=null||before.func_185887_b(world,pos)<0)return false;
        if(before==next)return true;
        return before.isAir(world,pos)||!MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(world,pos,before,player));
    }
    void stock(){
        TileEntity post=world.func_175625_s(sign);
        if(post instanceof SignTileEntity){
            SignTileEntity tile=(SignTileEntity)post;
            tile.func_212365_a(1,new StringTextComponent(player.func_200200_C_().getString()));
            tile.func_212365_a(2,new StringTextComponent("的家"));
            tile.func_70296_d();
            world.func_184138_a(sign,world.func_180495_p(sign),world.func_180495_p(sign),3);
        }
        EntityPlayerConfiguration progress=EntityPlayerConfiguration.loadFromEntityData(player);
        if(player.func_184812_l_()||!progress.builtStarterHouse){
            if(chest!=null&&d.has(STOCK)&&cfg.addChestContents){
                BuildingMethods.FillChest(world,chest);
                // 原包没有 wuestutilities。旧图纸回退为石剑，新版其余十二组开关仍由 Prefab 管理。
                if(cfg.addSword&&world.func_175625_s(chest) instanceof IInventory){
                    IInventory supplies=(IInventory)world.func_175625_s(chest);
                    for(int i=0;i<supplies.func_70302_i_();i++)
                        if(supplies.func_70301_a(i).func_77973_b()==com.wuest.prefab.ModRegistry.SwiftBladeStone.get())
                            supplies.func_70299_a(i,new ItemStack(net.minecraft.item.Items.field_151052_q));
                    supplies.func_70296_d();
                }
            }
            if(furnace!=null)BuildingMethods.FillFurnaces(world,new ArrayList<>(Collections.singletonList(furnace)));
        }
        progress.builtStarterHouse=true;
        progress.saveToPlayer(player);
        Prefab.network.sendTo(new PlayerEntityTagMessage(progress.getModIsPlayerNewTag(player)),
            player.field_71135_a.field_147371_a,NetworkDirection.PLAY_TO_CLIENT);
    }
    void storeOre(List<ItemStack> items){
        if(oreChest==null||!(world.func_175625_s(oreChest) instanceof IInventory))return;
        IInventory box=(IInventory)world.func_175625_s(oreChest);
        for(ItemStack stack:items){
            for(int i=0;i<box.func_70302_i_()&&!stack.func_190926_b();i++){
                ItemStack current=box.func_70301_a(i);
                if(current.func_190926_b()){box.func_70299_a(i,stack);break;}
                if(!ItemStack.func_179545_c(current,stack)||!ItemStack.func_77970_a(current,stack))continue;
                int add=Math.min(stack.func_190916_E(),current.func_77976_d()-current.func_190916_E());
                if(add>0){stack.func_190918_g(add);current.func_190917_f(add);}
            }
        }
        box.func_70296_d();
    }
    boolean place(){
        outline();
        for(Map.Entry<BlockPos,BlockState> e:plan.entrySet())if(!permitted(e.getKey(),e.getValue()))return false;
        List<BlockSnapshot> snapshots=new ArrayList<>();
        List<ItemStack> ore=new ArrayList<>();
        boolean accepted=false;
        try{
            for(Map.Entry<BlockPos,BlockState> e:plan.entrySet()){
                BlockPos pos=e.getKey();
                BlockState old=world.func_180495_p(pos),next=e.getValue();
                if(old==next)continue;
                snapshots.add(BlockSnapshot.create(world.func_234923_W_(),world,pos,18));
                if(oreChest!=null&&dug.contains(pos)&&!old.isAir(world,pos))
                    ore.addAll(Block.func_220070_a(old,world,pos,null));
                if(!world.func_180501_a(pos,next,18)&&world.func_180495_p(pos)!=next)return false;
            }
            if(snapshots.isEmpty()||ForgeEventFactory.onMultiBlockPlace(player,snapshots,Direction.UP))return false;
            accepted=true;
        }finally{
            if(!accepted)for(int i=snapshots.size()-1;i>=0;i--)snapshots.get(i).restore(true,false);
        }
        target.item.func_190918_g(1);
        player.field_71070_bA.func_75142_b();
        player.func_70634_a(target.pos.func_177958_n()+.5,target.pos.func_177956_o()+1,target.pos.func_177952_p()+.5);
        stock();
        storeOre(ore);
        return true;
    }
}
