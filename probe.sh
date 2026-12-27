gradle -q dumpApi || exit 1
CP=$(tr '\n' ':' < cp.txt)
for j in $(grep -iE 'geckolib|PlayerAnim' cp.txt); do
  echo "== $j"
  unzip -Z1 "$j" | grep -E '(GeoItem|GeoItemRenderer|GeoModel|DefaultedItemGeoModel|GeoRenderProvider|AnimationController|PlayerAnimationFactory|PlayerAnimationAccess|PlayState|RawAnimation|AnimationControllers|GeckoLibUtil|DataTickets|AnimationTest)[^/$]*\.class$' | sed 's/\.class$//; s#/#.#g' > names.txt
  cat names.txt
  [ -s names.txt ] && javap -public -classpath "$CP" $(cat names.txt)
done
