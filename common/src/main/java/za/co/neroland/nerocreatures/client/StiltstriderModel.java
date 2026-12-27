package za.co.neroland.nerocreatures.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/** Stiltstrider: a hull on stilts. A plain block shape; the generated model from {@code art/models/stiltstrider.json} replaces this class. */
public class StiltstriderModel extends CreatureModel {

    public static final CreatureArt ART = new CreatureArt("stiltstrider", false, 2.0F, 2.5F, true, false,
            CreatureArt.Variants.NONE, new CreatureArt.Cull(8.0F, 18.0F, 1.0F));

    public StiltstriderModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-14.0F, -80.0F, -18.0F, 28.0F, 24.0F, 36.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 512, 512);
    }
}
