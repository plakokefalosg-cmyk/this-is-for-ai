<script module lang="ts">
    let entered = false;
</script>

<script lang="ts">
    let {waves = true, splash = true}: {waves?: boolean, splash?: boolean} = $props();
    let show = $state(!entered);

    function enter(e?: KeyboardEvent) {
        if (e && e.key !== "Enter") return;
        entered = true;
        show = false;
    }

    const paws = Array.from({length: 24}, (_, i) => ({
        x: (i % 2 ? 76 : 2) + (i * 37) % 22,
        size: 18 + (i * 7) % 22,
        time: 14 + (i * 5) % 12,
        delay: (i * 13) % 26,
    }));
</script>

<svelte:window onkeydown={enter}/>

{#if waves}
<div class="paws" aria-hidden="true">
    {#each paws as p, i (i)}
        <svg viewBox="0 0 40 40" style="left:{p.x}%; width:{p.size}px; animation-duration:{p.time}s; animation-delay:-{p.delay}s">
            <ellipse cx="20" cy="27" rx="10" ry="8"/>
            <circle cx="7" cy="18" r="4.5"/><circle cx="15" cy="9" r="4.5"/>
            <circle cx="26" cy="9" r="4.5"/><circle cx="33" cy="18" r="4.5"/>
        </svg>
    {/each}
</div>
{/if}

{#if show && splash}
    <button class="splash" onclick={() => enter()}>
        <img src="img/kitty.png" alt="Kitty Client"/>
        <span>Press to enter</span>
    </button>
{/if}

<style>
  .paws { position: fixed; inset: 0; overflow: hidden; pointer-events: none; fill: rgba(255, 179, 92, .22); }
  .paws svg { position: absolute; bottom: -50px; animation: rise linear infinite; }
  @keyframes rise { to { transform: translateY(-110vh) rotate(40deg); } }
  .splash { position: fixed; inset: 0; z-index: 100; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 24px; background: #0b0a10; border: 0; color: #f4eee8; cursor: pointer; font: inherit; }
  img { width: 180px; }
  span { text-decoration: underline; }
</style>
