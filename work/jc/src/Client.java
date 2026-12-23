package local.jurassic;

import com.google.gson.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import java.io.*;
import java.util.*;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import local.jurassic.Jurassic.*;

final class Client {
    static void init(IEventBus bus){
        bus.addListener(Client::setup);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(Client::label);
    }
    static void label(net.minecraftforge.event.entity.player.ItemTooltipEvent e){
        net.minecraft.item.ItemStack s=e.getItemStack();
        if(s.func_190926_b())return;
        ResourceLocation id=s.func_77973_b().getRegistryName();
        if(id==null||!Jurassic.ID.equals(id.func_110624_b()))return;
        List<net.minecraft.util.text.ITextComponent> text=e.getToolTip();
        net.minecraft.nbt.CompoundNBT n=s.func_77978_p();
        if(s.func_77973_b() instanceof Hatch&&((Hatch)s.func_77973_b()).adult){
            text.add(line("性别 · "+Hatch.GENDER[Hatch.gender(s)]+"　右键空气切换","e"));
            text.add(line("潜行放出幼体，右键刷怪笼设置物种","b"));
            return;
        }
        if(s.func_77973_b() instanceof Figures.Figure){
            net.minecraft.nbt.CompoundNBT state=s.func_179543_a("jurassicraft");
            int mode=state==null?0:Math.floorMod(state.func_74762_e("GenderMode"),3);
            text.add(line("手办外观 · "+Hatch.GENDER[mode]+"　右键空气切换","e"));
        }
        if(id.func_110623_a().matches("deposit_.+|fossil_block_.+|nest_fossil.*"))
            text.add(line("先用石膏绷带包裹，再用石镐或更好的镐采集","e"));
        if(n==null){
            if(id.func_110623_a().equals("storage_disc"))text.add(line("空白光盘","c"));
            return;
        }
        if(n.func_74764_b("DNAQuality")){
            int q=Genetics.quality(s);
            text.add(line("DNA 品质 · "+q+"%",q>75?"a":q>50?"e":q>25?"6":"c"));
            if(q<100&&id.func_110623_a().endsWith("_genome"))text.add(line("在 DNA 组合机合并同物种光盘，达到 100% 后合成","7"));
        }
        String dna=n.func_74779_i("Genetics");
        if(dna.matches("[ACGT]{10}"))text.add(line("遗传序列 · "+dna,"b"));
        if(n.func_74764_b("Gender"))text.add(line("性别 · "+(n.func_74767_n("Gender")?"雄性":"雌性"),"d"));
    }
    static net.minecraft.util.text.ITextComponent line(String value,String color){
        return new net.minecraft.util.text.StringTextComponent("\u00a7"+color+value+"\u00a7r");
    }
    static void setup(FMLClientSetupEvent event) {
        RenderingRegistry.registerEntityRenderingHandler(Gallery.TYPE.get(),net.minecraft.client.renderer.entity.PaintingRenderer::new);
        event.enqueueWork(()->net.minecraft.client.gui.ScreenManager.func_216911_a(LabMenu.TYPE.get(),LabView::new));
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(Figures.TILE.get(),Figures.Render::new);
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(Lab.DEVICE.get(),LabRenderer::new);
        for(String id:new String[]{"fossil_grinder","cleaning_station","moss"})net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(Jurassic.blocks.get(id).get(),net.minecraft.client.renderer.RenderType.func_228643_e_());
        for(String name:Lab.FLORA)net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(Jurassic.blocks.get(name).get(),net.minecraft.client.renderer.RenderType.func_228643_e_());
        for(String name:new String[]{"calamites_leaves","ginkgo_leaves","clear_glass"})net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(Jurassic.blocks.get(name).get(),net.minecraft.client.renderer.RenderType.func_228641_d_());
        RenderingRegistry.registerEntityRenderingHandler(Behaviour.VENOM.get(),mgr->new net.minecraft.client.renderer.entity.SpriteRenderer<Behaviour.Venom>(mgr,net.minecraft.client.Minecraft.func_71410_x().func_175599_af(),.45f,false));
        RenderingRegistry.registerEntityRenderingHandler(Jeep.TYPE.get(),Jeep.Render::new);
        for(Kind k:Kind.values())RenderingRegistry.registerEntityRenderingHandler(k.type.get(),manager->
            new MobRenderer<Dino,Body>(manager,new Body(k),k.w*.37f){
                {func_177094_a(new Eyelids(this));}
                @Override public ResourceLocation func_110775_a(Dino d){
                    String sex=d.life.has(Life.MALE)?"male":"female";
                    return new ResourceLocation(Jurassic.ID,"textures/entity/"+k.id+"_"+sex+"_adult.png");
                }
                @Override protected void func_225620_a_(Dino d,MatrixStack m,float ticks){
                    float scale=k.young+(k.scale-k.young)*d.life.fraction();
                    m.func_227862_a_(scale,scale,scale);
                }
            });
    }
    static final class Eyelids extends net.minecraft.client.renderer.entity.layers.LayerRenderer<Dino,Body>{
        Eyelids(MobRenderer<Dino,Body> parent){super(parent);}
        @Override public void func_225628_a_(MatrixStack m,net.minecraft.client.renderer.IRenderTypeBuffer buf,int light,Dino d,float a,float b,float c,float e,float f,float g){
            if(d.func_82150_aj()||!d.life.has(Life.SLEEP)&&!d.life.dead()&&d.field_70173_aa%100>=4)return;
            ResourceLocation tex=new ResourceLocation(Jurassic.ID,"textures/entity/"+d.k.id+(d.life.has(Life.MALE)?"_male":"_female")+"_eyelid.png");
            func_229141_a_(func_215332_c(),tex,m,buf,light,d,1,1,1);
        }
    }
    // 旧模型每个关节的局部坐标、欧拉角插值；旋转取短弧，防止越过正负 π 时整圈翻转。
    static final class Part {
        ModelRenderer bone;
        float[][] frames;
        String name;
        Part(ModelRenderer bone,float[][] frames,String name){this.bone=bone;this.frames=frames;this.name=name;}
        float value(int a,int b,float mix,float weight,int i){
            float idle=frames[0][i],delta=frames[b][i]-frames[a][i];
            if(i>2)delta=(float)Math.IEEEremainder(delta,2*Math.PI);
            return idle+(frames[a][i]-idle+delta*mix)*weight;
        }
    }
    static final class Body extends EntityModel<Dino>{
        final List<Part> parts=new ArrayList<>();
        final List<ModelRenderer> roots=new ArrayList<>();
        int steps;
        final Map<String,int[]> clips=new HashMap<>();
        Body(Kind kind){
            this(kind.id);
        }
        Body(String id){
            String path="/assets/jurassicraft/poses/"+id+".json";
            try(InputStream stream=Client.class.getResourceAsStream(path);
                Reader in=new InputStreamReader(stream,"UTF-8")){
                JsonObject data=new JsonParser().parse(in).getAsJsonObject();
                field_78090_t=data.get("w").getAsInt(); field_78089_u=data.get("h").getAsInt();
                steps=data.get("steps").getAsInt();
                Gson gson=new Gson();
                if(data.has("clips"))for(Map.Entry<String,JsonElement> entry:data.getAsJsonObject("clips").entrySet())
                    clips.put(entry.getKey(),gson.fromJson(entry.getValue(),int[].class));
                for(JsonElement element:data.getAsJsonArray("bones")){
                    JsonObject j=element.getAsJsonObject();
                    int[] t=gson.fromJson(j.get("uv"),int[].class);
                    ModelRenderer bone=new ModelRenderer(this,t[0],t[1]);
                    bone.field_78809_i=j.get("mirror").getAsBoolean();
                    float[] v=gson.fromJson(j.get("box"),float[].class);
                    if(!j.get("hidden").getAsBoolean())bone.func_228301_a_(v[0],v[1],v[2],v[3],v[4],v[5],v[6]);
                    int parent=j.get("parent").getAsInt();
                    if(parent<0)roots.add(bone);else parts.get(parent).bone.func_78792_a(bone);
                    parts.add(new Part(bone,gson.fromJson(j.get("frames"),float[][].class),j.get("name").getAsString().toLowerCase(Locale.ROOT)));
                }
            } catch(Exception ex){throw new IllegalStateException("无法读取 "+path,ex);}
        }
        @Override public void func_225597_a_(Dino d,float swing,float weight,float age,float yaw,float pitch){
            if(d==null){
                for(Part part:parts){
                    ModelRenderer r=part.bone;float[] rest=part.frames[0];
                    r.field_78800_c=rest[0];r.field_78797_d=rest[1];r.field_78798_e=rest[2];
                    r.field_78795_f=rest[3];r.field_78796_g=rest[4];r.field_78808_h=rest[5];
                }
                return;
            }
            Life l=d.life;int act=l.get(Dino.ACTION);
            float since=Math.max(0,(int)d.field_70170_p.func_82737_E()-l.get(Dino.START)+age-d.field_70173_aa);
            boolean fixed=l.dead()||l.resting()||l.has(Life.SITTING);
            String name=l.dead()?"death":l.has(Life.SLEEP)?"sleep":l.has(Life.REST)||l.has(Life.SITTING)?"rest":act>0&&act<Life.CLIPS.length?Life.CLIPS[act]:"";
            if(!clips.containsKey(name)){
                if(name.equals("roar")||name.equals("head"))name="call";
                if(!clips.containsKey(name))name="";
            }
            boolean loop=name.isEmpty();
            if(loop)name=d.func_70090_H()&&clips.containsKey("swim")?"swim":weight>.68f&&clips.containsKey("run")?"run":"walk";
            int[] range=clips.get(name);if(range==null)range=clips.get("walk");
            int first=range[0],count=range[1];float frame;
            if(loop){frame=Math.abs((swing*.10f*count)%count);weight=Math.min(1,weight*1.5f);}
            else if(fixed){frame=l.dead()?Math.min(count-1,since/5):count-1;weight=1;}
            else {
                float progress=Math.min(1,since/Life.DURATION[act]);
                frame=(count-1)*progress;
                weight=Math.min(1,Math.min(progress,1-progress)*5);
            }
            int a=first+(int)frame,b=first+(loop?((int)frame+1)%count:Math.min(count-1,(int)frame+1));
            float mix=frame-(int)frame;
            if(fixed){yaw=0;pitch=0;}
            for(Part part:parts){
                ModelRenderer r=part.bone;
                r.field_78800_c=part.value(a,b,mix,weight,0);
                r.field_78797_d=part.value(a,b,mix,weight,1);
                r.field_78798_e=part.value(a,b,mix,weight,2);
                r.field_78795_f=part.value(a,b,mix,weight,3);
                r.field_78796_g=part.value(a,b,mix,weight,4);
                r.field_78808_h=part.value(a,b,mix,weight,5);
                if(part.name.equals("head")||part.name.equals("head1")||part.name.equals("head 1")){
                    r.field_78796_g+=Math.max(-50,Math.min(50,yaw))*.012f;
                    r.field_78795_f+=pitch*.01f+(fixed?0:.018f*(float)Math.sin(age*.1));
                }
                if(!fixed&&part.name.startsWith("tail"))r.field_78796_g+=.014f*(float)Math.sin(age*.07+part.name.hashCode()%13*.42);
            }
        }
        @Override public void func_225598_a_(MatrixStack m,IVertexBuilder v,int light,int overlay,float r,float g,float b,float a){
            for(ModelRenderer root:roots)root.func_228309_a_(m,v,light,overlay,r,g,b,a);
        }
    }
}

