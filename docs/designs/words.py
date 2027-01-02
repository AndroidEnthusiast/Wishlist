import re,sys
# Words the owner or the text review refused: vague, or a second word for the same thing (docs/decisions/overhaul.md).
s=open(sys.argv[1]).read();s=s[s.index("const P={"):]
BAD=["you bring","do you bring","opened from a link","free for others again","let someone else","goes with your message","all caught up","group made","runs the group","takes over from you","new link made","what would you love","take a photo","choose a photo","no thanks","i got it","most wanted","you’re in<","ask secretly","knows who to buy","know who to buy","secret santa"]
hit=[b for b in BAD if b in s.lower()];print('unclear words:',hit or 'none');sys.exit(bool(hit))
