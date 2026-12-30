package endfieldindustrylib.EFworld.blocks.AICTransport;

import arc.graphics.Color;
import arc.graphics.g2d.TextureRegion;
import arc.struct.Seq;
import arc.util.Eachable;
import arc.util.Time;
import mindustry.entities.units.BuildPlan;
import mindustry.graphics.MultiPacker;
import mindustry.type.Category;
import mindustry.type.ItemStack;
import mindustry.world.Edges;
import mindustry.world.Tile;
import mindustry.world.blocks.distribution.Router;
import mindustry.world.meta.BlockGroup;
import mindustry.type.Item;
import mindustry.gen.Building;

public class Splitter extends Router {
    public TextureRegion baseRegion, baseCellRegion, cellRegion, selectRegion;

    public Splitter(String name) {
        super(name);
        rotate = true;
        health = 40;
        size = 1;
        drawCached = false;
        drawDynamic = true;
        group = BlockGroup.transportation;
        category = Category.distribution;
        requirements(Category.distribution, ItemStack.with());
    }

    @Override
    public void load() {
        super.load();
        baseRegion = TransportLayers.opt(name + "-base");
        baseCellRegion = TransportLayers.opt(name + "-base-cell");
        cellRegion = TransportLayers.opt(name + "-cell");
        selectRegion = TransportLayers.opt(name + "-select");
        String pfx = minfo.mod != null ? minfo.mod.name + "-" : "";
        TransportLayers.loadArrows(pfx);
    }

    @Override
    public TextureRegion[] icons() {
        Seq<TextureRegion> list = new Seq<>(4);
        if (baseRegion != null) list.add(baseRegion);
        if (baseCellRegion != null) list.add(baseCellRegion);
        list.add(region);
        if (cellRegion != null) list.add(cellRegion);
        return list.toArray(TextureRegion.class);
    }

    @Override
    public void createIcons(MultiPacker packer) {
        super.createIcons(packer);
        TransportLayers.createCompositeIcon(packer, "block-" + name + "-full", baseRegion, baseCellRegion, region, cellRegion, selectRegion);
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list) {
        TransportLayers.draw(baseRegion, baseCellRegion, region, cellRegion, plan.drawx(), plan.drawy(), plan.rotation * 90f, TransportLayers.planTeamColor());
    }

    @Override
    public void drawOverlay(float x, float y, int rotation) {
        TransportLayers.select(selectRegion, x, y, rotation * 90f);
    }

    public class SplitterBuild extends RouterBuild {
        private int nextDir = 0;
        private final float[] lastArrowIn = {
            -TransportLayers.ARROW_COOLDOWN, -TransportLayers.ARROW_COOLDOWN,
            -TransportLayers.ARROW_COOLDOWN, -TransportLayers.ARROW_COOLDOWN
        };
        private final float[] lastArrowOut = {
            -TransportLayers.ARROW_COOLDOWN, -TransportLayers.ARROW_COOLDOWN,
            -TransportLayers.ARROW_COOLDOWN, -TransportLayers.ARROW_COOLDOWN
        };

        @Override
        public void draw() {
            TransportLayers.draw(baseRegion, baseCellRegion, region, cellRegion, x, y, drawrot(), team.color);
        }

        @Override
        public void handleItem(Building source, Item item) {
            super.handleItem(source, item);
            if (source != null && source.tile != null) {
                Tile facing = Edges.getFacingEdge(source.tile, tile);
                int inDir = facing != null ? tile.relativeTo(facing) : -1;
                if (inDir >= 0 && inDir < 4 && (Time.time - lastArrowIn[inDir] >= TransportLayers.ARROW_COOLDOWN || Time.time < lastArrowIn[inDir])) {
                    lastArrowIn[inDir] = Time.time;
                    TransportLayers.spawnArrowIn(x, y, inDir, Color.white);
                }
            }
        }

        @Override
        public void updateTile() {
            if (items.total() > 0) {
                int direction = rotation;
                int inputDir = (direction + 2) & 3;
                int[] outputs = new int[3];
                int idx = 0;
                for (int i = 0; i < 4; i++) {
                    if (i != inputDir) outputs[idx++] = i;
                }

                for (int i = 0; i < 3; i++) {
                    int tryIdx = (nextDir + i) % 3;
                    int dir = outputs[tryIdx];
                    Building other = nearby(dir);
                    if (other != null && other.acceptItem(this, items.first())) {
                        other.handleItem(this, items.take());
                        if (Time.time - lastArrowOut[dir] >= TransportLayers.ARROW_COOLDOWN || Time.time < lastArrowOut[dir]) {
                            lastArrowOut[dir] = Time.time;
                            TransportLayers.spawnArrowOut(x, y, dir, Color.white);
                        }
                        nextDir = (tryIdx + 1) % 3;
                        break;
                    }
                }
            }
        }

        @Override
        public boolean acceptItem(Building source, Item item) {
            if (source == null || source.tile == null || items.total() > 0) return false;
            Tile facing = Edges.getFacingEdge(source.tile, tile);
            if (facing == null) return false;
            int inputDir = (rotation + 2) & 3;
            return tile.relativeTo(facing) == inputDir;
        }
    }
}