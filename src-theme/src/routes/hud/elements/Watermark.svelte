<script lang="ts">
    import {onMount} from "svelte";
    import {listen} from "../../../integration/ws";
    import type {ClientPlayerDataEvent, FpsChangeEvent} from "../../../integration/events";
    import type {PlayerData} from "../../../integration/types";

    let fps = $state(0);
    let player: PlayerData | null = $state(null);
    let time = $state("");

    listen("fps", (e: FpsChangeEvent) => fps = e.fps);
    listen("clientPlayerData", (e: ClientPlayerDataEvent) => player = e.playerData);

    onMount(() => {
        const tick = () => time = new Date().toLocaleTimeString([], {hour: "2-digit", minute: "2-digit"});
        tick();
        const timer = setInterval(tick, 5000);
        return () => clearInterval(timer);
    });
</script>

<div class="bar">
    <img src="img/lb-logo.svg" alt="logo"/>
    <b>Kitty Client</b>
    <span>{fps} fps</span>
    {#if player}
        <span>{(Math.hypot(player.velocity.x, player.velocity.z) * 20).toFixed(1)} b/s</span>
        <span>{player.blockPosition.x} {player.blockPosition.y} {player.blockPosition.z}</span>
        <span>♥ {Math.ceil(player.health)}</span>
        <span>🍖 {player.food}</span>
    {/if}
    <span>{time}</span>
</div>

<style lang="scss">
  .bar {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 6px 14px;
    border-radius: 999px;
    background: rgba(8, 8, 10, .82);
    border: 1px solid rgba(255, 255, 255, .18);
    box-shadow: 0 0 14px rgba(255, 255, 255, .15);
    color: #ddd;
    font-size: 13px;
    white-space: nowrap;
  }
  b { color: white; }
  img { height: 22px; }
</style>
