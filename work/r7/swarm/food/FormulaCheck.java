package jurassic.diet;

public final class FormulaCheck {
    public static void main(String[] args){
        double[] input=new double[13];
        Formula global=new Formula(Formula.DEFAULT);
        for(int n=0;n<=12;n++)for(int hunger=1;hunger<=20;hunger++){
            input[0]=n;input[5]=hunger;
            double expected=Math.pow(1-n/12.,Math.min(hunger,8));
            if(Math.abs(global.value(input)-expected)>1e-6)throw new AssertionError(n);
        }
        input[0]=1;
        if(new Formula("MAX(0, 1 - count/2)").value(input)!=.5)throw new AssertionError("分组");
        if(new Formula("IF(count >= 1 && count <= 2,ROUND(2^3^2/3,2),0)").value(input)!=170.67)throw new AssertionError("条件");
        if(new Formula("1 / 0").value(input)!=1)throw new AssertionError("除零");
        try{new Formula("foo(1)");throw new AssertionError("错误输入");}catch(IllegalArgumentException ok){}
        System.out.println("FOODPORT_FORMULA 260+4 OK");
    }
}
