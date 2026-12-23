from pathlib import Path
w=Path(__file__).resolve().parents[1]
j=w/'jc/src'; b=w/'baseline06/jc/src'
def get(n):return (b/(n+'.java')).read_text('utf-8-sig')
def put(n,s):(j/(n+'.java')).write_text(s,encoding='utf8')
s=get('Jurassic').replace('Jeep.init();','Life.init();Behaviour.init();Jeep.init();')
s=s.replace('        for(ConfiguredFeature<?,?> f:ores)', '''        if(Behaviour.SPAWN.get()){
            String c=e.getCategory().name();
            int[] rate={5,10,25,15,10,5,10};
            for(Kind k:Kind.values()){
                boolean yes=k==Kind.DILOPHOSAURUS?c.equals("FOREST"):k==Kind.VELOCIRAPTOR?c.matches("JUNGLE|FOREST"):k==Kind.GALLIMIMUS?c.matches("PLAINS|SAVANNA|DESERT"):c.matches("PLAINS|FOREST");
                if(yes)e.getSpawns().getSpawner(EntityClassification.CREATURE).add(new net.minecraft.world.biome.MobSpawnInfo.Spawners(k.type.get(),rate[k.ordinal()],1,Math.min(4,Life.HERD[k.ordinal()])));
            }
        }
        for(ConfiguredFeature<?,?> f:ores)''')
s=s.replace('            int amount=Feeding.value', '''            if(life.dead())return ActionResultType.PASS;
            if(s.func_190926_b()&&hand==Hand.MAIN_HAND)return life.interact(player,hand);
            int amount=Feeding.value''')
s=s.replace('        String genes;int boost;', '''        final Life life;
        String genes;int boost;
        @Override protected void func_70088_a(){super.func_70088_a();Life.define(field_70180_af);}
        @Override public void func_184206_a(net.minecraft.network.datasync.DataParameter<?> key){
            super.func_184206_a(key);
            if(life!=null&&field_70170_p.field_72995_K&&(key==Life.GROWN||key==Life.FLAGS))func_213323_x_();
        }
        @Override public boolean func_70097_a(DamageSource src,float n){
            if(life!=null&&life.dead())return life.harvest(src);
            boolean result=super.func_70097_a(src,n);
            if(result&&life!=null&&!life.dead())life.injury(src);
            return result;
        }
        @Override public boolean func_70652_k(Entity e){
            if(life.locked()||life.friendly(e))return false;
            life.action(Life.ATTACK);func_184609_a(Hand.MAIN_HAND);
            return super.func_70652_k(e);
        }
        @Override public boolean func_184652_a(PlayerEntity p){return life!=null&&!life.dead()&&func_213311_cf()<1.5f&&super.func_184652_a(p);}
        @Override public boolean func_70631_g_(){return life==null?super.func_70631_g_():life.stage()<3;}
        @Override public void func_70624_b(LivingEntity target){
            if(target!=null&&life!=null&&(life.locked()||life.avoid>0||life.friendly(target)))target=null;
            super.func_70624_b(target);
        }''')
a=s.index('        @Override public void func_70071_h_()')
e=s.index('        @Override public void func_213281_b',a)
s=s[:a]+'''        @Override public void func_70071_h_(){int before=func_70874_b();super.func_70071_h_();life.tick(before);}
''' +s[e:]
s=s.replace('appetite.write(n);','appetite.write(n);life.save(n);').replace('appetite.read(n);','appetite.read(n);life.load(n);')
s=s.replace('this.k=k;genes=', 'this.k=k;life=new Life(this);genes=')
s=s.replace('            field_70714_bg.func_75776_a(1,new MeleeAttackGoal', '''            field_70714_bg.func_75776_a(0,new Behaviour.Direct(this));
            field_70714_bg.func_75776_a(1,new MeleeAttackGoal''')
s=s.replace('            field_70714_bg.func_75776_a(3,new TemptGoal', '''            field_70714_bg.func_75776_a(3,new Behaviour.Follow(this,true));
            field_70714_bg.func_75776_a(4,new Behaviour.Forage(this));
            field_70714_bg.func_75776_a(4,new Behaviour.Follow(this,false));
            field_70714_bg.func_75776_a(3,new TemptGoal''')
a=s.index('            if(k.carnivore)field_70715_bh')
e=s.index('        @Override public boolean func_70877',a)
s=s[:a]+'''        }
        @Override public EntitySize func_213305_a(Pose pose){
            if(k==null||life==null)return super.func_213305_a(pose);
            float a=life.fraction();
            return EntitySize.func_220314_b(k.bw+(k.w-k.bw)*a,(k.bh+(k.h-k.bh)*a)*(life.dead()||life.resting()?.55f:1f));
        }
        @Override public boolean func_70878_b(AnimalEntity other){
            return other instanceof Dino&&other.func_200600_R()==func_200600_R()&&!life.dead()&&!((Dino)other).life.dead()
                &&(!Behaviour.MATE.get()||life.has(Life.MALE)!=((Dino)other).life.has(Life.MALE))&&super.func_70878_b(other);
        }
''' +s[e:]
s=s.replace('            return young;}','''            young.life.justBorn=true;
            if(life.owner!=null&&other instanceof Dino&&life.owner.equals(((Dino)other).life.owner))young.life.owner=life.owner;
            return young;}''')
s=s.replace('return k.normal.get();','return life!=null&&life.locked()?null:k.normal.get();')
s=s.replace('if(!adult)d.func_70873_a(-24000);','d.life.spawn(c.func_195996_i(),c.func_195999_j(),adult);').replace('            if(c.func_195999_j()==null||','''            if(d.life.owner!=null)c.func_195999_j().func_146105_b(new net.minecraft.util.text.StringTextComponent(d.func_145748_c_().getString()+" 已认主，空手右键发布指令"),true);
            if(c.func_195999_j()==null||''')
put('Jurassic',s)
s=get('Lab').replace('(d.func_70631_g_()?"幼年":"成年")','d.life.status()').replace('Math.round(d.k.hp)','Math.round(d.func_110138_aP())').replace('"恐龙需要食物和饮水，请预留水池。','"普通放生可认主的幼体，潜行放生为野生；腕龙和霸王龙不会认主。","空手右键发指令，成长超过 75% 后潜行空手右键打开驮包。","恐龙需要食物和饮水，请预留水池。')
put("Lab",s)
put('Feeding',get('Feeding').replace('void eat(int amount){','void eat(int amount){\n            d.life.action(Life.EAT);').replace('            d.func_184609_a(Hand.MAIN_HAND);',''))
put('Park',get('Park').replace('d.appetite.water=d.appetite.maximum;', 'd.life.action(Life.DRINK);d.appetite.water=d.appetite.maximum;').replace('if(step>=3&&step<=6)', 'if(step==6)n.func_74757_a("Gender",input.func_77942_o()&&input.func_77978_p().func_74764_b("Gender")?input.func_77978_p().func_74767_n("Gender"):r.nextBoolean());\n            if(step>=3&&step<=6)'))
put('Client',get('Client').replace('        RenderingRegistry.registerEntityRenderingHandler(Jeep.', '''        RenderingRegistry.registerEntityRenderingHandler(Behaviour.VENOM.get(),mgr->new net.minecraft.client.renderer.entity.SpriteRenderer<Behaviour.Venom>(mgr,net.minecraft.client.Minecraft.func_71410_x().func_175599_af(),.45f,false));
        RenderingRegistry.registerEntityRenderingHandler(Jeep.''').replace('(d.func_110124_au().getLeastSignificantBits()&1)==0','d.life.has(Life.MALE)').replace('d.func_70631_g_()?k.young:k.scale','k.young+(k.scale-k.young)*d.life.fraction()'))
p=j/'Life.java'
s=p.read_text('utf-8-sig')
if 'LivingDeathEvent' not in s:
 s=s.replace('        WIRE.registerMessage(0','''        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,Life::death);
        WIRE.registerMessage(0''').replace('    static void init(){','''    static void death(net.minecraftforge.event.entity.living.LivingDeathEvent e){
        if(!(e.getEntityLiving() instanceof Dino)||e.getEntityLiving().field_70170_p.field_72995_K)return;
        Dino d=(Dino)e.getEntityLiving();
        if(e.getSource()==DamageSource.field_76380_i){d.life.drop();return;}
        e.setCanceled(true);
        if(d.life.dead())d.func_70606_j(1);else d.life.die();
    }
    static void init(){''')
p.write_text(s,encoding='utf8')
