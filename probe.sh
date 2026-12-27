gradle -q dumpApi || exit 1
CP=$(tr '\n' ':' < cp.txt)
G=$(grep -i 'geckolib-fabric' cp.txt)
echo "#A"; javap -public -classpath "$CP" com.geckolib.animatable.SingletonGeoAnimatable com.geckolib.animatable.GeoAnimatable 'com.geckolib.animatable.manager.AnimatableManager$ControllerRegistrar' com.geckolib.animation.state.AnimationTest com.geckolib.animation.RawAnimation com.geckolib.renderer.GeoItemRenderer\$RenderData | grep -vE 'equals|hashCode|toString'
echo "#B"; unzip -Z1 "$G" | grep -iE 'special|assets/.*\.json' | head -30
javap -public -classpath "$CP" 'com.zigythebird.playeranim.api.PlayerAnimationFactory$FactoryHolder' 'com.zigythebird.playeranimcore.animation.AnimationController$AnimationStateHandler'
echo "#C"; unzip -Z1 "$G" | grep -E 'Special|loading/loader|GeckoLibResources' | head -20
javap -c -p -classpath "$CP" $(unzip -Z1 "$G" | grep -E '(GeckoLibResources|GeckoLibSpecialRenderer)\.class$' | sed 's/\.class$//; s#/#.#g') | grep -E 'String |^public|class ' | head -40
echo "#END"
