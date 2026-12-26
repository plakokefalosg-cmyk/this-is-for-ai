<script lang="ts">
    import {onMount} from "svelte";
    import {setTyping} from "../../integration/rest";
    import {loadMusic} from "../hud/elements/music";

    let cfg = $state(loadMusic());
    $effect(() => localStorage.setItem("kitty.music", JSON.stringify(cfg)));
    onMount(() => () => {
        setTyping(false);
    });

    const sliders = [["Size", "size", 14, 72], ["Left %", "x", 0, 100], ["Top %", "y", 0, 100],
        ["Float height", "height", 0, 30], ["Float speed", "speed", 1, 8], ["Glow", "glow", 0, 30],
        ["Opacity %", "opacity", 20, 100], ["Timing offset", "offset", -10, 10]] as const;
    const toggles = [["Show on HUD", "show"], ["Floating letters", "floating"], ["Rainbow", "rainbow"],
        ["Next line", "next"], ["Music card", "card"], ["Italic", "italic"]] as const;
</script>

<div class="page" onfocusin={(e) => setTyping(e.target instanceof HTMLTextAreaElement || (e.target instanceof HTMLInputElement && e.target.type === "text"))} onfocusout={() => setTyping(false)}>
    <section>
        <label>Song title <input type="text" bind:value={cfg.title}/></label>
        <label>Audio link (optional) <input type="text" placeholder="https://…/song.mp3" bind:value={cfg.url}/></label>
        <label for="lrc">Timed lyrics (.lrc text)</label>
        <textarea id="lrc" rows="10" placeholder="[00:05.00] First line of your song" bind:value={cfg.lyrics}></textarea>
        <button onclick={() => { cfg.startedAt = Date.now(); cfg.playing = !cfg.playing; }}>{cfg.playing ? "Stop" : "Play"}</button>
    </section>
    <section>
        <label>Color <input type="color" bind:value={cfg.color}/></label>
        <label>Font
            <select bind:value={cfg.font}>
                {#each ["sans-serif", "serif", "monospace", "cursive"] as font (font)}<option>{font}</option>{/each}
            </select>
        </label>
        {#each sliders as [name, key, min, max] (key)}
            <label>{name} <input type="range" {min} {max} bind:value={cfg[key]}/> {cfg[key]}</label>
        {/each}
        {#each toggles as [name, key] (key)}
            <label>{name} <input type="checkbox" bind:checked={cfg[key]}/></label>
        {/each}
    </section>
</div>

<style>
  .page { position: fixed; inset: 90px 40px 40px; overflow-y: auto; display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 14px; align-content: start; color: #fff; }
  section { background: rgba(34, 24, 30, .95); border-radius: 12px; padding: 14px; display: flex; flex-direction: column; gap: 8px; }
  label { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
  textarea, input[type="text"], select { background: #120d10; color: inherit; border: 1px solid #55404c; border-radius: 6px; padding: 6px; }
  button { background: #ff8fc7; color: #2b1b2c; border: 0; border-radius: 6px; padding: 8px; font-weight: 700; cursor: pointer; }
</style>
