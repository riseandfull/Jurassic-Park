package sonar.core.api.blocks;

/** 沿用旧版方块的连接编号。 */
public interface IConnectedBlock {
    int[] getConnections();
}
