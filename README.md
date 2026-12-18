# Phone Mod (Fabric, Minecraft 1.21.11, client-side only)

## Keys (rebind under Controls > Phone Mod)
* **P** - take the phone out of your pocket / put it away. It docks in your **left hand**, bottom-left, and you keep playing.
* **G** - **free your mouse** to use the docked phone. A pointer appears and the phone grows a little. Press **G or Esc** to let go; the phone stays docked.
* **R** or the *Rotate* button - vertical <-> horizontal.

## Apps
* **Messages** - chat with other players who have the mod. Rides on `/msg` whispers with an invisible tag (works on any server with /msg; both players need the mod).
* **Camera** - see-through viewfinder; shutter saves a normal screenshot.
* **Music** - drag `.mp3` / `.wav` files onto the game window while the phone is in free-mouse mode (or use *Folder* -> `.minecraft/phone_music`). Play / **pause**, next, previous, **volume bar**, elapsed time.
* **Videos** - YouTube search and TikTok. Currently open in your real browser (see below).
* **Lane Dash** - original 3-lane endless runner where YOU (your skin's face) are the runner. A/D or click left/right = lane, W/Space = jump, S = slide. Only runs while the mouse is freed.

## Build
1. JDK 21. 2. `gradle wrapper --gradle-version 9.2.1` once (or import in IntelliJ). 3. `./gradlew build`.
4. Put `build/libs/phonemod-1.0.0.jar` in `.minecraft/mods` with Fabric Loader 0.18.x + Fabric API for 1.21.11.

## Notes
* Written against 1.21.11 Yarn mappings; it could not be compiled where it was written. Send me any Gradle error and I'll fix it.
* In-phone YouTube/TikTok needs an embedded Chromium (the MCEF mod). Not included yet.

## Get the .jar without installing anything
1. Create a free GitHub repository and upload the contents of this folder (including the hidden `.github` folder).
2. Open the repo's **Actions** tab, wait for "Build phone mod" to finish (a few minutes).
3. Open the finished run and download the **phonemod-jar** artifact. Inside is the mod `.jar` (use the one without `-sources`).
