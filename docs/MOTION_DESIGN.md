# Motion design

| Motion | Juicy starting point |
| --- | --- |
| Button hover | 1.035 scale, 1.5 GUI-pixel magnetic distance |
| Button press | 0.96 scale, action follows vanilla timing |
| Button shine | Single 550 ms pass at default speed on hover entry, clipped to the button |
| Item hover | 1.10 scale, 0.75 GUI-pixel displacement, up to 3° tilt |
| Item pickup | Scale response anchored to the cursor |
| Item placement and count | Responsive damped pulses on the tracked interaction |
| Sliders | Responsive deformation during drag, small visual smoothing outside drag |
| Tooltips | 125 ms fade from readable opacity and up to 1.4% initial shrink |
| Tooltip follow | Corner nearest the cursor trails it by up to 3 GUI pixels on a stiff critically damped spring. The rest swings about that corner by up to 3.5°, and the far corner moves at most 6 GUI pixels. The swing is driven by the corner's acceleration, so it starts with the movement and settles after the cursor stops. It restarts from rest when the positioner flips the tooltip to another corner. |
| Menu arrival | Up to 1.75 GUI pixels of lift and 180 ms scrim fade |
| Menu stagger | Optional 20 ms between eligible widgets, capped at 60 ms |

The presets adjust the strength, angular frequency, and damping ratio. Physical response uses displacement and velocity endpoints. Short input interruptions carry the current spring velocity forward. When an element reaches the configured displacement and velocity thresholds, its spring snaps to rest. A frame gap over 1.5 seconds clears transient widget and inventory state before settling toward the current visual targets.

Aim for about 180–220 ms for hover, 220–260 ms for release, and 60–80 ms for the initial press response. Tune by observing the controls in-game at multiple frame rates and GUI scales. These are tuning targets and will vary with the preset and interaction. Keep absolute transforms small at adjacent hitboxes. Wait for explicit testing before increasing overlap.
