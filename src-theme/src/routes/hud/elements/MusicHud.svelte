<script lang="ts">
    import {onMount} from "svelte";
    import {loadMusic} from "./music";

    let cfg = $state(loadMusic());
    let elapsed = $state(0);
    let audio = $state<HTMLAudioElement>();

    let lines = $derived(cfg.lyrics.split("\n").flatMap(row => {
        const text = row.replace(/\[[^\]]*\]/g, "").trim();
        return [...row.matchAll(/\[(\d+):(\d+(?:\.\d+)?)\]/g)].map(t => ({at: Number(t[1]) * 60 + Number(t[2]), text}));
    }).sort((a, b) => a.at - b.at));
    let index = $derived(lines.findLastIndex(line => line.at <= elapsed + cfg.offset));

    onMount(() => {
        const timer = setInterval(() => {
            cfg = loadMusic();
            elapsed = cfg.playing ? (Date.now() - cfg.startedAt) / 1000 : 0;
            if (!audio) return;
            if (!cfg.playing) return audio.pause();
            if (audio.ended || elapsed > audio.duration) return;
            if (Math.abs(audio.currentTime - elapsed) > 1.5) audio.currentTime = elapsed;
            if (audio.paused) audio.play().catch(() => {});
        }, 200);
        return () => clearInterval(timer);
    });

    const time = (s: number) => `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, "0")}`;
</script>

{#if cfg.url}
    <audio bind:this={audio} src={cfg.url}></audio>
{/if}

{#if cfg.show && cfg.playing}
    {#if cfg.card}
        <div class="card">♪ {cfg.title || "Now playing"} · {time(elapsed)}</div>
    {/if}
    <div class="lyrics" class:rainbow={cfg.rainbow} class:italic={cfg.italic}
         style="left:{cfg.x}%; top:{cfg.y}%; color:{cfg.color}; font-family:{cfg.font}; font-size:{cfg.size}px; opacity:{cfg.opacity / 100}; text-shadow:0 0 {cfg.glow}px currentColor; --lift:{cfg.height}px; --time:{9 - cfg.speed}s">
        {#key index}
            <div>
                {#each [...(lines[index]?.text ?? "")] as letter, i (i)}
                    <span class:floating={cfg.floating} style="animation-delay:-{i * 0.12}s">{letter}</span>
                {/each}
            </div>
        {/key}
        {#if cfg.next}
            <small>{lines[index + 1]?.text ?? ""}</small>
        {/if}
    </div>
{/if}

<style>
  .card { position: fixed; top: 12px; left: 50%; transform: translateX(-50%); background: rgba(20, 14, 18, .8); color: #fff; padding: 8px 16px; border-radius: 20px; }
  .lyrics { position: fixed; transform: translate(-50%, -50%); text-align: center; font-weight: 700; white-space: pre; }
  .italic { font-style: italic; }
  small { display: block; font-size: .55em; opacity: .55; }
  span { display: inline-block; }
  .floating { animation: float var(--time) ease-in-out infinite alternate; }
  .rainbow { animation: hue 6s linear infinite; }
  @keyframes float { from { transform: translateY(calc(-1 * var(--lift))); } to { transform: translateY(var(--lift)); } }
  @keyframes hue { to { filter: hue-rotate(360deg); } }
</style>
