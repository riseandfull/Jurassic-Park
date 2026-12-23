package squeek.applecore.api.hunger;

/** 让统计读写接口也能用于只拿到原版 FoodStats 的调用方。 */
public interface FoodState {
    float exhaustion();
    void exhaustion(float value);
    void regenTimer(int ticks);
    void starveTimer(int ticks);
}
