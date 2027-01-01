package endfieldindustrylib.EFworld.blocks.AICTransport;

import arc.graphics.g2d.TextureRegion;
import arc.util.Eachable;
import mindustry.entities.units.BuildPlan;
import mindustry.graphics.MultiPacker;
import mindustry.type.Category;
import mindustry.type.ItemStack;
import mindustry.world.blocks.distribution.Junction;
import mindustry.world.meta.BlockGroup;

public class BeltBridge extends Junction {
    public TextureRegion cellRegion, selectRegion;

    public BeltBridge(String name) {
        super(name);
        speed = 0.008f;
        capacity = 1;
        health = 60;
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
        cellRegion = TransportLayers.opt(name + "-cell");
        selectRegion = TransportLayers.opt(name + "-select");
    }

    @Override
    public TextureRegion[] icons() {
        return cellRegion != null ? new TextureRegion[]{region, cellRegion} : new TextureRegion[]{region};
    }

    @Override
    public void createIcons(MultiPacker packer) {
        super.createIcons(packer);
        TransportLayers.createCompositeIcon(packer, "block-" + name + "-full", null, null, region, cellRegion, selectRegion);
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list) {
        TransportLayers.draw(null, null, region, cellRegion, plan.drawx(), plan.drawy(), 0f, TransportLayers.planTeamColor());
    }

    @Override
    public void drawOverlay(float x, float y, int rotation) {
        TransportLayers.select(selectRegion, x, y, 0f);
    }

    public class BeltBridgeBuild extends JunctionBuild {
        @Override
        public void draw() {
            TransportLayers.draw(null, null, region, cellRegion, x, y, 0f, team.color);
        }
    }
}