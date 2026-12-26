// Kitty Client addition (December 2026), GPL-3.0
package net.ccbluex.liquidbounce.injection.mixins.minecraft.render.entity;

import net.ccbluex.liquidbounce.features.module.modules.render.ModuleKittyEmotes;
import net.ccbluex.liquidbounce.interfaces.EntityRenderStateAddition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class MixinHumanoidModelEmote {

    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"), require = 0)
    private void kittyEmote(HumanoidRenderState state, CallbackInfo ci) {
        if (((EntityRenderStateAddition) state).liquid_bounce$getEntity() == Minecraft.getInstance().player) {
            ModuleKittyEmotes.INSTANCE.pose(head, body, rightArm, leftArm, rightLeg, leftLeg);
        }
    }
}
