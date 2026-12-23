from pathlib import Path
s=Path('work/jc/src')
p=s/'Jurassic.java'
t=p.read_text(encoding='utf8').replace('START=EntityDataManager.func_187226_a(Dino.class,DataSerializers.field_187192_b);','''START=EntityDataManager.func_187226_a(Dino.class,DataSerializers.field_187192_b),
            VITAL=EntityDataManager.func_187226_a(Dino.class,DataSerializers.field_187192_b);
        static final DataParameter<String> SEQUENCE=EntityDataManager.func_187226_a(Dino.class,DataSerializers.field_187194_d);''').replace('                appetite.eat(amount);','                appetite.eat(amount);Botany.effect(this,Specimens.id(s.func_77973_b()));')
p.write_text(t,encoding='utf8')
p=s/'Life.java';t=p.read_text(encoding='utf8').replace('data.func_187214_a(START,0);','data.func_187214_a(START,0);data.func_187214_a(SEQUENCE,"");data.func_187214_a(VITAL,0);')
t=t.replace('    void tick(int before){','''    void publish(){
        Feeding.Appetite a=d.appetite;
        int value=100*a.energy/a.maximum|100*a.water/a.maximum<<7|quality<<14;
        if(owner!=null)value|=1<<21;
        if(leader!=null&&leader!=d)value|=1<<22;
        if(avoid>0)value|=1<<23;
        if(d.func_70638_az()!=null)value|=1<<24;
        if(a.hungry())value|=1<<25;
        set(VITAL,value);
        if(!d.genes.equals(d.func_184212_Q().func_187225_a(SEQUENCE)))d.func_184212_Q().func_187227_b(SEQUENCE,d.genes);
    }
    void tick(int before){''').replace('        if(attackDelay>0)attackDelay--;','        if(d.field_70173_aa%20==1)publish();\n        if(attackDelay>0)attackDelay--;')
t=t.replace('    static class Open {','''    static class GuidePacket {final int target;GuidePacket(int n){target=n;}}
    static void showGuide(PlayerEntity p,Dino d){
        if(!(p instanceof ServerPlayerEntity))return;
        if(d!=null)d.life.publish();
        WIRE.send(PacketDistributor.PLAYER.with(()->(ServerPlayerEntity)p),new GuidePacket(d==null?-1:d.func_145782_y()));
    }
    static class Open {''').replace('        WIRE.registerMessage(0,Open.class','''        WIRE.registerMessage(2,GuidePacket.class,(m,b)->b.writeInt(m.target),b->new GuidePacket(b.readInt()),(m,c)->{
            NetworkEvent.Context ctx=c.get();ctx.enqueueWork(()->GuideView.open(m.target));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        WIRE.registerMessage(0,Open.class''')
p.write_text(t,encoding='utf8')
p=s/'Lab.java';t=p.read_text(encoding='utf8')
t=t[:t.index('            if(!w.field_72995_K)for(String s:new String[]')]+'''            Life.showGuide(p,null);
'''+t[t.index('            return ActionResult.func_226248_a_'):]
t=t[:t.index('            Dino d=(Dino)e;')]+'''            Life.showGuide(p,(Dino)e);
'''+t[t.index('            return ActionResultType.SUCCESS;',t.index('            Dino d=(Dino)e;')):]
p.write_text(t,encoding='utf8')

