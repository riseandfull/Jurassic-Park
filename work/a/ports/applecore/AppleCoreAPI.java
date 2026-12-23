package squeek.applecore.api;

public final class AppleCoreAPI {
    private AppleCoreAPI(){}
    public static final IAppleCoreAccessor accessor=Engine.INSTANCE;
    public static final IAppleCoreMutator mutator=Engine.INSTANCE;
    public static final IAppleCoreDispatcher dispatcher=Engine.INSTANCE;
}
