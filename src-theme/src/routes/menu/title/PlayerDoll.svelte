<script lang="ts">
    import {onMount} from "svelte";
    import {getSession} from "../../../integration/rest";

    // [name, width, height, textureX, textureY, left, top, pivotX]
    const parts: [string, number, number, number, number, number, number, number][] = [
        ["leg", 4, 12, 4, 20, 4, 20, 2], ["leg2", 4, 12, 20, 52, 8, 20, 2],
        ["arm", 4, 12, 44, 20, 0, 8, 3], ["arm2", 4, 12, 36, 52, 12, 8, 1],
        ["body", 8, 12, 20, 20, 4, 8, 4], ["head", 8, 8, 8, 8, 4, 0, 4],
    ];
    const size = 5;

    let skin = $state("");
    let x = $state(120);
    let y = $state(200);
    let swing = $state(0);

    onMount(() => {
        let targetX = x, targetY = y, speed = 0, frame = 0;
        const move = (e: MouseEvent) => {
            targetX = e.clientX + 46;
            targetY = e.clientY + 12;
        };
        const tick = () => {
            const step = (targetX - x) * 0.14;
            x += step;
            y += (targetY - y) * 0.14;
            // A damped pendulum, pushed by how fast the player is being pulled
            speed += step * 0.35 - swing * 0.06;
            speed *= 0.9;
            swing = Math.max(-80, Math.min(80, swing + speed));
            frame = requestAnimationFrame(tick);
        };
        window.addEventListener("mousemove", move);
        frame = requestAnimationFrame(tick);

        getSession().then(session => {
            const image = new Image();
            const url = `https://mc-heads.net/skin/${session.uuid}`;
            image.onload = () => skin = url;
            image.src = url;
        }).catch(() => {});

        return () => {
            window.removeEventListener("mousemove", move);
            cancelAnimationFrame(frame);
        };
    });
</script>

<div class="doll" aria-hidden="true" style="left:{x - 8 * size}px; top:{y}px; transform:rotate({swing * 0.5}deg)">
    {#each parts as [name, w, h, u, v, left, top, pivot] (name)}
        <i style="width:{w * size}px; height:{h * size}px; left:{left * size}px; top:{top * size}px;
                transform-origin:{pivot * size}px 0;
                transform:rotate({name === "head" || name === "body" ? 0 : swing * (name.endsWith("2") ? 0.6 : 1) + (name === "arm" ? 12 : name === "arm2" ? -12 : 0)}deg);
                background-color:{name === "head" ? "#ff9f43" : name === "body" ? "#222228" : "#c9742c"};
                {skin ? `background-image:url(${skin}); background-size:${64 * size}px; background-position:-${u * size}px -${v * size}px;` : ""}"></i>
    {/each}
</div>

<style>
  .doll { position: fixed; width: 80px; height: 160px; z-index: 50; pointer-events: none; transform-origin: 50% 0; }
  i { position: absolute; image-rendering: pixelated; }
</style>
