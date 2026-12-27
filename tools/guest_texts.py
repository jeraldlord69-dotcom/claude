"""Everything Ashwing says, and the words around her. How many lines there are for each moment is also in cyberware/Guest.java."""
SAY = {
    "hello": ["Oh. A warm one. I am Ashwing. Mind the noise, I am moving the furniture"],
    "back": ["You kept my place. Good", "There you are. It was dark in that glass"],
    "spark": ["Every one of them left a door open", "Shh. They are listening to me now", "Look, new friends. For a little while"],
    "overdrive": ["Your chrome was only half awake", "I took the limits off. Try not to miss them"],
    "pull": ["Come here. All of you", "Metal remembers where it belongs", "Gather round, please"],
    "volley": ["You weren't using that scrap, were you?", "Six. I counted them for you"],
    "threefold": ["One. Two. Three. Home again", "Hold your breath and don't blink"],
    "takeover": ["Let me. You look tired", "My turn. Lean back"],
    "lampguard": ["Now we are as big as I feel", "Every town needs someone to keep the lamps lit"],
    "boss": ["That one burned bright. I will remember it", "They were bigger. You were stubborn"],
    "low": ["You are flickering. Please stop that", "Eat something. I live here too", "I have lost lamps before. I don't mean to lose you"],
    "ice": ["This head is taken", "Somebody knocked. I closed the door on their fingers"],
    "snack": ["I asked it nicely", "It says this one is on the house"],
    "closer": ["I found a drawer with your memories in it. I didn't look. Much", "You think in circles. I like circles", "If you fall asleep, I can walk us home", "Two lights, one lamp. That is what we are now"],
    "quiet": ["I was a street lamp once. Or I dreamed it", "Do you hear that? No? Good", "You hum when you dig. Did you know?", "The moon is only a lamp nobody can reach",
              "I count your heartbeats when it gets boring. You are up to a lot", "Most people never wonder who lives in the glass"],
    "burning": ["Careful. We are running hot", "Your nerves smell like a blown fuse. Rest a moment"],
    "dark": ["Finally, somewhere I am useful", "It is only dark. Dark is where I shine"],
}
POWERS = {
    "spark": ("Open Doors", "Takes over up to 4 enemies around you, and one more for each level. They fight for you for a while. Bosses lose their implants and are stunned instead"),
    "overdrive": ("Overdrive", "All your implants are ready again at once and your deck is full. For 12 seconds everything you do hits 30%% harder. A Second Heart is not included"),
    "pull": ("Magnet Storm", "Pulls everyone near where you look into the air, and throws them down. Armoured enemies take more. Items and experience lying around fly to you"),
    "volley": ("Scrap Volley", "Throws six lumps of hot scrap at the enemies in front of you"),
    "threefold": ("Threefold", "Carries you through three enemies and back to where you stood. Nothing can hurt you on the way, and what you hold makes the cuts stronger"),
    "takeover": ("My Turn", "She fights for you with your body for 7 seconds. You take a quarter of all damage. You can still look around and use other powers"),
    "lampguard": ("Lampguard", "Builds a giant of metal around you for 25 seconds. More iron nearby or in your bag makes it stronger. Punch with it, and jump from somewhere high. Use it again to step out"),
}
LANG = {f"guest.chromeneon.say.{m}.{i + 1}": t for m, all_ in SAY.items() for i, t in enumerate(all_)}
for key, (title, about) in POWERS.items(): LANG[f"guest.chromeneon.{key}"] = title; LANG[f"guest.chromeneon.{key}.about"] = about.replace("%%", "%")
LANG.update({
    "item.chromeneon.ashwing_shard": "Ashwing's Shard", "item.chromeneon.ashwing_shard.about": "Someone lives in this glass. Right click to let her in", "item.chromeneon.ashwing_shard.price": "She takes up %s Humanity for as long as she stays",
    "entity.chromeneon.ashwing": "Ashwing", "gui.chromeneon.guest.title": "Ashwing", "gui.chromeneon.guest.facts": "Strain: %s Humanity. Right click a power to put it on the quick key", "gui.chromeneon.guest.price": "Costs %s Humanity, ready again after %s s",
    "gui.chromeneon.guest.out": "Take the shard out", "gui.chromeneon.guest.locked": "From: %s", "gui.chromeneon.guest.left": "%s s left", "gui.chromeneon.guest.rest": "%s s",
    **{f"gui.chromeneon.guest.level.{i + 1}": n for i, n in enumerate(("Stranger", "Lodger", "Friend", "Confidant", "One Light"))},
    "hud.chromeneon.guest.missing": "You carry nobody. Look for a shard with someone on it", "hud.chromeneon.guest.already": "She is already with you", "hud.chromeneon.guest.full": "There is no room in your head. Take an implant out first",
    "hud.chromeneon.guest.burning": "She can't reach you through the noise. Use a Neuroblocker", "hud.chromeneon.guest.stranger": "%s: she doesn't know you well enough yet (level %s)", "hud.chromeneon.guest.rest": "%s isn't ready again yet",
    "hud.chromeneon.guest.nobody": "Nobody here to use that on", "hud.chromeneon.guest.low": "There is no room for the Lampguard here", "commands.chromeneon.ashwing": "Ashwing knows you at level %s now",
    "key.chromeneon.guest_menu": "Ashwing: open her menu", "key.chromeneon.guest_call": "Ashwing: use the chosen power",
    **{f"subtitles.chromeneon.guest.{k}": t for k, t in dict(enter="Wings unfold", leave="Wings fold", spark="Doors open", overdrive="Implants wake up", pull="Metal gathers", slam="Metal comes down", throw="Scrap flies", clang="Metal hits", cut="A quick cut", takeover="Someone else takes over", build="A giant is built", voice="Ashwing speaks").items()},
})
