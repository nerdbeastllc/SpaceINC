# Release: licensing and AI disclosure

Checked on 2026-12-01; voices added 2026-12-09 (made with ElevenLabs; see `docs/voice-script.md`).
Re-checked 2026-12-10 against `build.gradle` (LWJGL 3.3.6, JOML 1.10.7, protobuf 4.29.3, SnakeYAML 2.3,
JLayer 1.0.1: all in the notices, unchanged) and the shipped voice files: 707 lines, of which 699 are
AI-voiced recordings and 8 are silent placeholders still to be recorded (game review phases 7 and 10).
Rules change, so re-read the linked pages before releasing.
None of this is legal advice.

## Where the legal text lives

| Text | File |
|---|---|
| End User License Agreement | `src/main/resources/legal/EULA.txt` |
| AI content notice | `src/main/resources/legal/AI-CONTENT.txt` |
| Third-party notices and source offer | `src/main/resources/legal/THIRD-PARTY-NOTICES.txt` |
| Full third-party license texts | `src/main/resources/legal/licenses/` |
| Repository copyright notice | `LICENSE` |

The game shows the first three, and the build copies the folder beside the packaged game.

- If the agreement changes, raise the number on its `Version` line. Players are then
  asked to accept it again.
- If a library is added, removed or upgraded, update the notices and license texts.

## Steam

In Steamworks, Content Survey, "Generative Artificial Intelligence Content",
declare **pre-generated** content only (nothing is generated while the game runs).
Suggested description:

> The music, the character voices and much of the visual content in SpaceINC were
> created with generative AI tools during development. This content ships with the
> game. The game does not generate any content with AI while it is running.

- Include any store page art, screenshots, trailers or text made with AI.
- Valve says AI tools used only to speed up development are not the focus of that
  section: https://partner.steamgames.com/doc/gettingstarted/contentsurvey
- Add the agreement as the game's EULA in Steamworks so Steam shows it too.

## EU AI Act, Article 50

Applies from 2 August 2026: https://artificialintelligenceact.eu/article/50/

- The duty to mark AI output in a machine-readable way falls on the **providers** of
  the AI systems (the generator tools).
- A **deployer** must disclose AI-made image, audio or video that is a "deep fake":
  content resembling real people, objects, places or events that would falsely appear
  authentic. For evidently artistic or fictional works the duty is limited to
  disclosing that such content exists, without spoiling enjoyment of the work, no
  later than first exposure.
- Stylized game art and instrumental music may well not be deep fakes. The notice on
  the first-launch screen discloses them anyway.
- The character voices are synthetic speech. They were designed in ElevenLabs Voice
  Design for fictional characters, not cloned from real people, so they should not
  resemble anyone real. The notice discloses them too. Never clone or imitate a real
  person's voice for a character.

## Before releasing

- [ ] Have a lawyer review the agreement, the notices and the source code offer.
- [ ] Confirm each AI tool used allows commercial use of its output on the plan used
      when the content was made, and keep proof (especially for the music and the
      ElevenLabs voices).
- [ ] Note that purely AI-generated material may not be protected by copyright, so
      the agreement may be the main protection for it.
- [ ] Confirm the owner name is exactly as registered: NERDBEAST LLC.
- [ ] Keep `nerdbeastllc@gmail.com` monitored; it is the published contact, and the
      source code offer commits to answering it for three years after each sale.
- [ ] Check the packaged build contains `legal/` and `runtime/legal/`.
- [ ] Replace or keep the placeholder combat sound effects (`tools/make_placeholder_sounds.py`,
      listed under `sounds` in `items.yaml`). They are made by a script, not by AI, so they
      need no AI disclosure, but they are placeholders.
- [ ] Run `python3 tools/check_voice_script.py`: every voiced line in config has its audio
      file and appears in the voice script.
- [ ] Record the lines under "To record" in `docs/voice-script.md`, so no silent placeholder ships.
