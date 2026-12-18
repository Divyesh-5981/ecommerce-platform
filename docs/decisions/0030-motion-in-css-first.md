# 0030. Motion in CSS first, the Motion library later

**Status:** Accepted, 18 December 2026

**Chosen:** the drawer, the fades and the swing of the price tag are plain CSS. Base UI marks an element while it arrives and leaves (`data-starting-style`, `data-ending-style`), and CSS moves it from there.

**Why now:** the plan named Motion 15.0.3, because 15.0.2 leaves closed drawers in the page. 15.0.3 came out on 15 December, so it is younger than seven days. Our rule says wait.

**Why it is not only a delay:** CSS runs without loading any JavaScript. The plan already said most effects are CSS. Motion comes in milestone 6, after 22 December, for the photo that grows from the list into the product page. That needs measuring in JavaScript.

**Reduced motion in one place:** a variable `--motion` is 1, or 0 when the device asks for less motion. Every distance is multiplied by it. With 0, things only fade. No component needs its own check.

**The price:** CSS cannot follow a finger or bounce like a spring. Where we need that, Motion does it.
