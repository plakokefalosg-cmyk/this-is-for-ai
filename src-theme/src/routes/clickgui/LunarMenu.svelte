<script lang="ts">
    import {onMount} from "svelte";
    import {getModules, getModuleSettings, setModuleSettings, setModuleEnabled, setTyping} from "../../integration/rest";
    import type {ConfigurableSetting, Module} from "../../integration/types";
    import type {ModuleToggleEvent} from "../../integration/events";
    import {listen} from "../../integration/ws";
    import GenericSetting from "./setting/common/GenericSetting.svelte";

    let modules = $state<Module[]>([]);
    let category = $state("All");
    let query = $state("");
    let selected = $state<string | null>(null);
    let settings = $state<ConfigurableSetting | null>(null);

    const defaults = {accent: "#2f8f57", opacity: 94, card: 140};
    let look = $state({...defaults});
    let loaded = false;
    try {
        look = {...defaults, ...JSON.parse(localStorage.getItem("lunar.look") ?? "{}")};
    } catch {
        // keep defaults if the saved value is unreadable
    }
    $effect(() => {
        const json = JSON.stringify(look);
        if (loaded) localStorage.setItem("lunar.look", json);
        loaded = true;
    });

    let categories = $derived(["All", ...new Set(modules.map(m => m.category))]);
    let shown = $derived(modules.filter(m =>
        (category === "All" || m.category === category) &&
        m.name.toLowerCase().includes(query.replaceAll(" ", "").toLowerCase())
    ));

    onMount(async () => {
        modules = await getModules();
    });

    listen("moduleToggle", (e: ModuleToggleEvent) => {
        const module = modules.find(m => m.name === e.moduleName);
        if (module) module.enabled = e.enabled;
    });

    async function openSettings(name: string) {
        selected = name;
        settings = null;
        const result = await getModuleSettings(name);
        if (selected === name) settings = result;
    }

    async function saveSettings() {
        if (!selected || !settings) return;
        await setModuleSettings(selected, settings);
        await openSettings(selected);
    }
</script>

    <div class="backdrop">
        <section class="window" style="--accent:{look.accent};--alpha:{look.opacity / 100};--card:{look.card}px">
            <header>
                {#each categories as c (c)}
                    <button class:active={category === c} onclick={() => { category = c; selected = null; }}>{c}</button>
                {/each}
                <input placeholder="Search mods" aria-label="Search mods" bind:value={query} onfocus={() => setTyping(true)} onblur={() => setTyping(false)}/>
            </header>

            {#if selected}
                <div class="settings">
                    <button onclick={() => selected = null}>Back to mods</button>
                    <h2>{selected}</h2>
                    {#if settings}
                        {#each settings.value as setting, i (setting.name)}
                            <GenericSetting path={`lunar.${selected}`} bind:setting={settings.value[i]} on:change={saveSettings}/>
                        {/each}
                    {/if}
                </div>
            {:else}
                <div class="cards">
                    {#each shown as m (m.name)}
                        <article title={m.description}>
                            <h3>{m.name}</h3>
                            <button onclick={() => openSettings(m.name)}>Options</button>
                            <button class="toggle" class:on={m.enabled} aria-pressed={m.enabled}
                                    onclick={() => setModuleEnabled(m.name, !m.enabled)}>
                                {m.enabled ? "Enabled" : "Disabled"}
                            </button>
                        </article>
                    {:else}
                        <p>No mods match that search.</p>
                    {/each}
                </div>
            {/if}
            <footer>
                <label>Accent <input type="color" bind:value={look.accent}/></label>
                <label>Opacity <input type="range" min="50" max="100" bind:value={look.opacity}/></label>
                <label>Card size <input type="range" min="110" max="220" bind:value={look.card}/></label>
                <button onclick={() => look = {...defaults}}>Reset look</button>
            </footer>
        </section>
    </div>

<style lang="scss">
  .backdrop { position: fixed; inset: 0; display: grid; place-items: center; }
  .window {
    width: min(760px, 90%); height: min(480px, 80%); display: flex; flex-direction: column;
    background: rgba(24, 26, 30, var(--alpha)); color: #eee; border-radius: 10px; overflow: hidden;
  }
  header { display: flex; flex-wrap: wrap; gap: 6px; padding: 12px; border-bottom: 1px solid #333840; }
  header input { margin-left: auto; background: #111317; color: inherit; border: 1px solid #333840; border-radius: 6px; padding: 6px 10px; }
  button { background: #2e323a; color: inherit; border: 0; border-radius: 6px; padding: 6px 10px; cursor: pointer; }
  button.active { background: #eee; color: #181a1e; }
  .cards {
    flex: 1; overflow-y: auto; display: grid; gap: 10px; padding: 12px;
    grid-template-columns: repeat(auto-fill, minmax(var(--card), 1fr)); align-content: start;
  }
  article { background: #23262d; border-radius: 8px; padding: 10px; display: flex; flex-direction: column; gap: 6px; text-align: center; }
  h3 { font-size: 13px; margin: 8px 0; overflow-wrap: anywhere; }
  .toggle { background: #8c3b3b; }
  .toggle.on { background: var(--accent); }
  footer { display: flex; flex-wrap: wrap; gap: 14px; align-items: center; padding: 10px 12px; border-top: 1px solid #333840; font-size: 12px; }
  label { display: flex; align-items: center; gap: 6px; }
  .settings { flex: 1; overflow-y: auto; padding: 12px; }
</style>
