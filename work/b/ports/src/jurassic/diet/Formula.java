package jurassic.diet;

import java.util.*;
import java.math.*;

/**
 * 将旧营养表达式解析成只读取数值变量的函数。表达式来自服务端配置，
 * 不运行脚本，不反射，不允许访问文件。每份配置只解析一次。
 */
final class Formula {
    static final String DEFAULT="MAX(0, (1 - count/12))^MIN(8, food_hunger_value)";
    static final List<String> VARIABLES=Arrays.asList("count","hunger_count","saturation_count","max_history_length",
        "cur_history_length","food_hunger_value","food_saturation_mod","cur_hunger","cur_saturation","total_food_eaten",
        "food_group_count","distinct_food_groups_eaten","total_food_groups");
    private interface Expr {double get(double[] vars);}
    private final String text;
    private final Expr root;
    private final boolean standard;
    // 原 EvalEx 的 DECIMAL32 在每一步运算后取整。12×8 的常用曲线预先算好，
    // 避免在每一帧的食物预览和烹饪排序中反复创建 BigDecimal。
    private static final MathContext PRECISION=MathContext.DECIMAL32;
    private static final float[][] DEFAULT_CURVE=new float[13][9];
    static {
        for(int n=0;n<=12;n++){
            BigDecimal base=BigDecimal.ONE.subtract(BigDecimal.valueOf(n).divide(BigDecimal.valueOf(12),PRECISION),PRECISION);
            for(int h=0;h<=8;h++)DEFAULT_CURVE[n][h]=base.pow(h,PRECISION).floatValue();
        }
    }
    private int pos,depth;
    Formula(String raw){
        if(raw==null||raw.length()>2048)throw new IllegalArgumentException("表达式过长");
        text=raw.toLowerCase(Locale.ROOT);
        standard=text.replaceAll("\\s","").equals(DEFAULT.toLowerCase(Locale.ROOT).replace(" ",""));
        root=parse(0);
        blank();
        if(pos!=text.length())throw syntax();
    }
    double value(double[] values){
        if(standard&&values[0]>=0&&values[0]==(int)values[0]&&values[5]>=0&&values[5]==(int)values[5])
            return DEFAULT_CURVE[Math.min(12,(int)values[0])][Math.min(8,(int)values[5])];
        try{
            double out=root.get(values);
            return Double.isFinite(out)?out:1;
        }catch(ArithmeticException|NumberFormatException ex){return 1;}
    }
    private RuntimeException syntax(){return new IllegalArgumentException("营养公式第 "+(pos+1)+" 个字符附近有误");}
    private void blank(){while(pos<text.length()&&Character.isWhitespace(text.charAt(pos)))pos++;}
    private boolean eat(String s){blank();if(!text.startsWith(s,pos))return false;pos+=s.length();return true;}
    private static final String[][] OPS={{"||"},{"&&"},{"!=","<>","==","="},{"<=",">=","<",">"},{"+","-"},{"*","/","%"},{"^"}};
    private Expr parse(int level){
        if(level>=OPS.length)return atom();
        Expr left=parse(level+1);
        while(true){
            String selected=null;
            for(String op:OPS[level])if(eat(op)){selected=op;break;}
            if(selected==null)return left;
            if("^".equals(selected)){
                if(++depth>32)throw syntax();
                Expr right=parse(level);
                depth--;
                return combine(selected,left,right);
            }
            left=combine(selected,left,parse(level+1));
        }
    }
    private static BigDecimal decimal(double x){return BigDecimal.valueOf(x);}
    private static double power(double base,double exponent){
        if(Math.abs(exponent)>4096)return Math.pow(base,exponent);
        double magnitude=Math.abs(exponent);
        int whole=(int)magnitude;
        BigDecimal n=decimal(base).pow(whole,PRECISION);
        if(magnitude>whole)n=n.multiply(decimal(Math.pow(base,magnitude-whole)),PRECISION);
        return exponent<0?BigDecimal.ONE.divide(n,PRECISION.getPrecision(),RoundingMode.HALF_UP).doubleValue():n.doubleValue();
    }
    private Expr combine(String op,Expr a,Expr b){
        switch(op){
            case "+":return v->decimal(a.get(v)).add(decimal(b.get(v)),PRECISION).doubleValue();
            case "-":return v->decimal(a.get(v)).subtract(decimal(b.get(v)),PRECISION).doubleValue();
            case "*":return v->decimal(a.get(v)).multiply(decimal(b.get(v)),PRECISION).doubleValue();
            case "/":return v->decimal(a.get(v)).divide(decimal(b.get(v)),PRECISION).doubleValue();
            case "%":return v->decimal(a.get(v)).remainder(decimal(b.get(v)),PRECISION).doubleValue();
            case "^":return v->power(a.get(v),b.get(v));
            case "=":case "==":return v->a.get(v)==b.get(v)?1:0;
            case "<>":case "!=":return v->a.get(v)!=b.get(v)?1:0;
            case "<=":return v->a.get(v)<=b.get(v)?1:0;
            case ">=":return v->a.get(v)>=b.get(v)?1:0;
            case "<":return v->a.get(v)<b.get(v)?1:0;
            case ">":return v->a.get(v)>b.get(v)?1:0;
            case "&&":return v->a.get(v)!=0&&b.get(v)!=0?1:0;
            case "||":return v->a.get(v)!=0||b.get(v)!=0?1:0;
            default:throw syntax();
        }
    }
    private Expr atom(){
        if(++depth>32)throw syntax();
        try{
            blank();
            if(eat("-")){Expr a=atom();return v->-a.get(v);}
            if(eat("+"))return atom();
            if(eat("!")){Expr a=atom();return v->a.get(v)==0?1:0;}
            if(eat("(")){Expr a=parse(0);if(!eat(")"))throw syntax();return a;}
            if(pos>=text.length())throw syntax();
            int begin=pos;
            char first=text.charAt(pos);
            if(Character.isDigit(first)||first=='.'){
                while(pos<text.length()&&("0123456789.".indexOf(text.charAt(pos))>=0))pos++;
                if(pos<text.length()&&text.charAt(pos)=='e'){
                    pos++;
                    if(pos<text.length()&&"+-".indexOf(text.charAt(pos))>=0)pos++;
                    while(pos<text.length()&&Character.isDigit(text.charAt(pos)))pos++;
                }
                double x=Double.parseDouble(text.substring(begin,pos));return v->x;
            }
            while(pos<text.length()&&(Character.isLetterOrDigit(text.charAt(pos))||text.charAt(pos)=='_'))pos++;
            if(pos==begin)throw syntax();
            String id=text.substring(begin,pos);
            if(!eat("(")){
                if(id.equals("pi"))return v->Math.PI;
                if(id.equals("true"))return v->1;
                if(id.equals("false"))return v->0;
                int i=VARIABLES.indexOf(id);
                if(i<0)throw syntax();
                return v->v[i];
            }
            List<Expr> args=new ArrayList<>();
            if(!eat(")")){
                do{args.add(parse(0));}while(eat(","));
                if(!eat(")"))throw syntax();
            }
            return function(id,args);
        }finally{depth--;}
    }
    private Expr function(String name,List<Expr> args){
        if(name.equals("random")&&args.isEmpty())return v->Math.random();
        if(args.isEmpty())throw syntax();
        Expr a=args.get(0);
        if(name.equals("min"))return v->{double x=Double.POSITIVE_INFINITY;for(Expr f:args)x=Math.min(x,f.get(v));return x;};
        if(name.equals("max"))return v->{double x=Double.NEGATIVE_INFINITY;for(Expr f:args)x=Math.max(x,f.get(v));return x;};
        if(name.equals("if")&&args.size()==3)return v->a.get(v)!=0?args.get(1).get(v):args.get(2).get(v);
        if(name.equals("round")&&args.size()==2)return v->decimal(a.get(v)).setScale(Math.max(-128,Math.min(128,(int)args.get(1).get(v))),PRECISION.getRoundingMode()).doubleValue();
        if(args.size()!=1)throw syntax();
        switch(name){
            case "abs":return v->Math.abs(a.get(v));
            case "sqrt":return v->Math.sqrt(a.get(v));
            case "floor":return v->Math.floor(a.get(v));
            case "ceiling":case "ceil":return v->Math.ceil(a.get(v));
            case "round":return v->Math.round(a.get(v));
            case "log":return v->Math.log(a.get(v));
            case "log10":return v->Math.log10(a.get(v));
            case "sin":return v->Math.sin(Math.toRadians(a.get(v)));
            case "cos":return v->Math.cos(Math.toRadians(a.get(v)));
            case "tan":return v->Math.tan(Math.toRadians(a.get(v)));
            case "asin":return v->Math.toDegrees(Math.asin(a.get(v)));
            case "acos":return v->Math.toDegrees(Math.acos(a.get(v)));
            case "atan":return v->Math.toDegrees(Math.atan(a.get(v)));
            case "sinh":return v->Math.sinh(a.get(v));
            case "cosh":return v->Math.cosh(a.get(v));
            case "tanh":return v->Math.tanh(a.get(v));
            case "rad":return v->Math.toRadians(a.get(v));
            case "deg":return v->Math.toDegrees(a.get(v));
            case "not":return v->a.get(v)==0?1:0;
            default:throw syntax();
        }
    }
}
