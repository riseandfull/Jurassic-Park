package jurassic.diet;
import java.math.*;
import com.udojava.evalex.Expression;
public class CompareCurve {
    public static void main(String[] args){
        double[] v=new double[13];
        Formula test=new Formula(Formula.DEFAULT);
        Expression old=new Expression(Formula.DEFAULT);
        int hunger=0,duration=0,precision=0;
        for(int count=0;count<=12;count++)for(int food=1;food<=20;food++){
            v[0]=count;v[5]=food;
            float before=old.with("count",BigDecimal.valueOf(count)).and("food_hunger_value",BigDecimal.valueOf(food)).eval().floatValue();
            double after=test.value(v);
            int ot=before>0?(int)(32/before):32767,nt=after>0?(int)(32/(float)after):32767;
            if(ot!=nt){duration++;if(duration<6)System.out.println("时间 "+count+"/"+food+" "+ot+" vs "+nt);}
            if(Math.round(food*before)!=Math.round(food*(float)after)){hunger++;System.out.println("饥饿 "+count+"/"+food+" "+before+" vs "+after);}
            if(before!=(float)after)precision++;
        }
        System.out.println("FOODPORT_ORIGINAL 260 组，饥饿差异 "+hunger+"，时间差异 "+duration+"，浮点差异 "+precision);
        if(args.length>0 && hunger+duration+precision!=0)throw new AssertionError("未与原版对齐");
    }
}
