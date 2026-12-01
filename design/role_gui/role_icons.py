"""16x16 pixel icons for role_panel.py, as rows of palette letters ('.' is empty)."""
PAL = {"w": "F0C75A", "W": "C9962F", "h": "8A5A2B", "g": "8FD05A", "G": "4E8F3A", "b": "7A4E2C", "B": "5A3720",
       "s": "DCE8F2", "S": "9DB4CA", "k": "3A475A", "K": "222C3A", "e": "FFF3C4", "o": "E88A3C", "O": "B55A22",
       "r": "E2605C", "R": "9E3038", "c": "6FD6F0", "C": "2F8FC0", "p": "C79BFF", "P": "8050D0", "x": "8B97A6", "X": "5F6B7A"}


def pad(rows):
    rows = [r.ljust(16, ".")[:16] for r in rows]
    return rows + ["." * 16] * (16 - len(rows))


PICKAXE = pad(["", "....SssssS", "...SsSSSSssS", "........hSssS", ".......hhh.SS", "......hhh..SS", ".....hhh....S",
               "....hhh", "...hhh", "..hhh", "..hh"])
STONE = pad(["", "", "....xxxxxx", "...xxxxxxxxx", "..xxxxXxxxxxx", "..xxxXXxxxxxxx", ".xxxxxxxxxXxxx", ".xxXxxxxxXXxxX",
             ".xxXXxxxxxxxxX", ".XxxxxxxxxxxXX", "..XxxxXXxxxXX", "...XXXXXXXXX"])
GEM = pad(["", "", "....cccccccc", "...csscccccCC", "..cssscccccCCC", "..cccccccccCCC", "...cccccccCCC", "....cccccCCC",
           ".....cccCCC", "......cCCC", ".......CC"])
GLOW_ORE = pad(["", ".w.....w.....w", "..w.........w", "....XXXXXXXX", "...XxxxxxxxxX", "...XxrrxxxxxX", ".w.XxrRxxrrxX.w",
                "...XxxxxxrRxX", "...XxxrrxxxxX", "...XxxrRxxxxX", "...XxxxxxxxxX", "....XXXXXXXX", "..w.........w", ".w.....w.....w"])
ROD = pad(["", "............hh", "...........hh.s", "..........hh..s", ".........hh...s", "........hh....s", ".......hh.....s",
           "......hh......s", ".....hh.......s", "...xhh.......sss", "..xXh........srr", "..hh.........rr"])
COOKED_FISH = pad(["....S....S", ".....S....S", "....S....S", "", "......oooooo", ".O...oowwooooo", ".OO.ooooowwooKoo", ".OOOooOooooooooo",
                   ".OO.ooOOooooooo", ".O...ooOOOooo", "......OOOOO"])
COIN = pad(["", "......wwww", "....wweeewww", "...wweeWWewww", "...wweWwwwwwW", "..wwweWwwwwwwW", "..wwwweeeWwwwW", "..wwwwwwwWwwwW",
            "...wwwwwwWwwW", "...wwweWWewwW", "....wwwwwwWW", "......WWWW"])
BOBBER = pad([".......s", ".......s", ".......s", "......rrr", ".....rrrrr", "....rrrrrrR", "....rrrrrrR", "....sssssSS", "....sssssSS",
              ".....ssSSS", "......SSS", ".ccc......cccc", "c..Cccc.ccC...cc", ".......c"])
SWORD = pad(["", "............sss", "...........ssSs", "..........ssSs", ".........ssSs", "........ssSs", ".......ssSs", "..w...ssSs",
             "..Ww.ssSs", "...WwSSs", "....WwS", "...hhWWw", "..hh...WW", "..wh"])
CRIT = pad([".......w", ".......w", "..w....w....w", "...w..www..w", "....wwweww", ".....weeeww", "....weersreew", "wwwweesrrseewwww",
            "....weersreew", ".....weeeww", "....wwweww", "...w..www..w", "..w....w....w", ".......w", ".......w"])
BAG = pad(["", ".....h...h", ".....hhhhh", "......bbb", ".....wwwww", "......bbb", ".....hhhhh", "....hhhhhhh", "...hhhhwhhhh",
           "..hhhhwwwhhhb", "..hhhhwhhhhhb", "..hhhhwwwhhhb", "..hhhhhhwhhbb", "...hhhwwwhbb", "....bbbbbbb"])
SKULL = pad(["", "....ssssssss", "...ssssssssSS", "..ssssssssssSS", "..ssssssssssSS", "..sKKKssKKKsSS", "..sKrKssKrKsSS", "..sKKKssKKKsSS",
             "..sssssKssssSS", "...ssssKsssSS", "....sssssSSS", "....sKsKsKsS", "....sKsKsKsS", ".....SSSSSS"])
ANVIL = pad(["", "", "..xxxxxxxxxxxx", ".xsssssssssssxx", "xxxxxxxxxxxxxXX", "..XXxxxxxxxxXX", "....XxxxxxXX", "......xxxX", "......xxxX",
             ".....xxxxXX", "...xxxxxxxXXX", "..xxxxxxxxxXXX", "..XXXXXXXXXXXX"])
HAMMER = pad(["", "......xxxx", ".....xssxxx", "......xssxxX", ".......xssxxX", "......hhxssxX", ".....hhh.xxXX", "....hhh...XX",
              "...hhh", "..hhh", ".hhh", ".hh"])
STAR = pad(["", ".......w", ".......w", "......wew", "......wew", ".wwwwwweewwwwww", "..wweeeeeeeeww", "....weeeeeew", ".....weeeew",
            ".....weeeew", "....weewweew", "....wew..wew", "...ww......ww"])
ESSENCE = pad(["", ".......p", "......ppp", ".....pspPp", "....pssppPP", "....psppppP", "...psspppPPP", "...pspppppPP", "...ppppppPPP",
               "....ppppPPP", "....pppPPPP", ".....pPPPP", "......PPP", ".......P"])
