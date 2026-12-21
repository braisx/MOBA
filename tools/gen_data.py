#!/usr/bin/env python3
"""Gera lang, modelos de item, partículas, loot tables e receitas."""
import json, os
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),"..","src","main","resources")
A=os.path.join(R,"assets","arcane_legacy"); D=os.path.join(R,"data","arcane_legacy")
def wr(p,o):
    os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(o,open(p,"w",encoding="utf-8"),ensure_ascii=False,indent=2)

CL=["infernal","tempestade","abismo","glacial","natureza","divino","cosmico","sanguineo"]
RAR=["common","uncommon","rare","epic","legendary","mythic"]
RN={"common":"Comum","uncommon":"Incomum","rare":"Rara","epic":"Épica","legendary":"Lendária","mythic":"Mítica"}
TYPES=["blade","spear","staff"]
BOSSES={"guardian_flame":"Guardião das Chamas","frozen_king":"Rei Congelado","abyss_dragon":"Dragão do Abismo","cosmic_titan":"Titã Cósmico","arcane_devourer":"Devorador Arcano"}

L={}
CLASS={
 "infernal":("Infernal","Domínio das chamas, explosões e destruição.","Chamas"),
 "tempestade":("Tempestade","Raios, velocidade e ataques instantâneos.","Raios"),
 "abismo":("Abismo","Sombras, teletransporte e manipulação da escuridão.","Sombras"),
 "glacial":("Glacial","Congelamento, barreiras e controle de inimigos.","Gelo"),
 "natureza":("Natureza","Cura, raízes e invocação de criaturas.","Vida"),
 "divino":("Divino","Luz, proteção e ataques sagrados.","Luz"),
 "cosmico":("Cósmico","Gravidade, distorção espacial e energia.","Gravidade"),
 "sanguineo":("Sanguíneo","Sacrifício de vida, roubo de energia e maldições.","Sangue")}
for k,(n,d,t) in CLASS.items():
    L[f"class.arcane_legacy.{k}"]=n; L[f"class.arcane_legacy.{k}.desc"]=d; L[f"class.arcane_legacy.{k}.tag"]=t
AB={
 "infernal":[("Bola de Fogo Arcana","Lança uma esfera flamejante que explode ao atingir o alvo, queimando inimigos ao redor."),
   ("Explosão Ígnea","Libera uma onda de fogo ao seu redor, causando grande dano, incendiando e arremessando inimigos."),
   ("Domínio das Chamas","Cria um campo de fogo no alvo que queima continuamente quem estiver dentro dele."),
   ("Fênix Voraz","Passiva: ao derrotar um inimigo, recupera vida e energia, ganha resistência ao fogo e explode em chamas."),
   ("Soberania Infernal","Transformação suprema: uma chuva de meteoros cai ao redor enquanto você arde com poder máximo por 30s.")],
 "tempestade":[("Raio Instantâneo","Dispara um raio que atravessa todos na linha de visão, causando dano e atordoando."),
   ("Passo Relâmpago","Avança como um relâmpago, ferindo inimigos no caminho e ganhando velocidade."),
   ("Campo de Tempestade","Cria uma tempestade localizada que fulmina inimigos e acelera você."),
   ("Carga Estática","Passiva: ao derrotar um inimigo, ganha velocidade e recupera energia."),
   ("Soberania da Tempestade","Transformação suprema: dezenas de raios caem sobre seus inimigos enquanto você se move na velocidade da luz.")],
 "abismo":[("Lâmina Sombria","Cria uma lâmina de energia sombria que corta inimigos à sua frente."),
   ("Passo das Sombras","Teletransporta o jogador por uma curta distância e o torna invisível por um instante."),
   ("Domínio Sombrio","Cria uma área escura que enfraquece, retarda e cega os inimigos."),
   ("Devorador de Almas","Passiva: absorve a energia dos inimigos derrotados, recuperando vida, energia e escudo."),
   ("Soberania do Abismo","Transformação suprema: um domínio colossal de trevas devora tudo ao seu redor por 30s.")],
 "glacial":[("Lança de Gelo","Arremessa uma lança congelante que causa dano e retarda o alvo."),
   ("Nova Glacial","Uma explosão de gelo congela e fere todos ao seu redor."),
   ("Barreira de Gelo","Cria uma zona gélida que retarda e fere inimigos enquanto protege você."),
   ("Coração Congelado","Passiva: ao derrotar um inimigo, ganha escudo de gelo e resistência."),
   ("Soberania Glacial","Transformação suprema: o zero absoluto congela todos ao redor e depois os estilhaça.")],
 "natureza":[("Espinho Verdejante","Dispara três espinhos venenosos que curam você ao atingir."),
   ("Raízes Prisioneiras","Raízes agarram os inimigos próximos, imobilizando-os e curando você."),
   ("Santuário Verde","Cria uma clareira que cura aliados e envenena inimigos."),
   ("Vida Eterna","Passiva: ao derrotar um inimigo, entra em regeneração acelerada."),
   ("Soberania da Natureza","Transformação suprema: invoca golens de ferro e lobos aliados e cria um santuário de cura.")],
 "divino":[("Raio Sagrado","Um feixe de luz que fere inimigos e queima mortos-vivos com fúria."),
   ("Escudo Divino","Remove efeitos negativos, concede absorção e resistência a você e aliados e repele inimigos."),
   ("Santuário de Luz","Uma área sagrada que cura aliados e queima mortos-vivos."),
   ("Graça Celestial","Passiva: ao derrotar um inimigo, cura você e aliados próximos."),
   ("Soberania Divina","Transformação suprema: cura total, escudo sagrado e colunas de luz que punem seus inimigos.")],
 "cosmico":[("Orbe Gravitacional","Lança um orbe lento que puxa inimigos em direção ao ponto de impacto."),
   ("Distorção Espacial","Dobra o espaço, puxando inimigos para um ponto à frente e concedendo queda suave."),
   ("Singularidade","Cria um buraco de gravidade que atrai e fere continuamente quem está por perto."),
   ("Energia Estelar","Passiva: ao derrotar um inimigo, recupera grande parte da sua energia."),
   ("Soberania Cósmica","Transformação suprema: uma singularidade colossal que implode causando dano devastador.")],
 "sanguineo":[("Lança de Sangue","Sacrifica 1,5 coração para disparar uma lança carmesim de enorme dano que rouba vida."),
   ("Pacto Carmesim","Sacrifica parte da vida para recuperar energia e ganhar força e velocidade."),
   ("Maldição Sanguínea","Uma zona maldita que definha inimigos e restaura sua vida."),
   ("Sede Eterna","Passiva: ao derrotar um inimigo, recupera muita vida."),
   ("Soberania Sanguínea","Transformação suprema: Lua de Sangue — poder absurdo, escudo e uma zona de drenagem massiva.")]}
for c in CL:
    for i,(n,d) in enumerate(AB[c]):
        L[f"ability.arcane_legacy.{c}.{i}"]=n; L[f"ability.arcane_legacy.{c}.{i}.desc"]=d
ATTR={"forca":("Força","Aumenta o dano físico (arma e punhos)."),"velocidade":("Velocidade","Aumenta a velocidade de movimento e de ataque."),
      "defesa":("Defesa","Aumenta armadura, resistência e vida máxima."),"inteligencia":("Inteligência","Aumenta o poder mágico de todas as habilidades."),
      "energia":("Energia","Aumenta a energia máxima e a velocidade de regeneração para usar magias.")}
for k,(n,d) in ATTR.items(): L[f"attr.arcane_legacy.{k}"]=n; L[f"attr.arcane_legacy.{k}.desc"]=d
for i,t in enumerate(["Despertado","Aprendiz Arcano","Mago","Mestre Arcano","Soberano","Lenda Arcana"]): L[f"title.arcane_legacy.{i}"]=t
L.update({
 "awaken.arcane_legacy.subtitle":"Seu poder despertou — %s","awaken.arcane_legacy.msg":"✦ O Núcleo Arcano despertou o poder %s dentro de você. Abra o menu com K.",
 "levelup.arcane_legacy":"✦ Nível %s! ✦","levelup.arcane_legacy.title_unlocked":"Novo título conquistado",
 "unlock.arcane_legacy.ability":"✦ Habilidade desbloqueada: %s","unlock.arcane_legacy.transform":"✦ Sua forma de transformação evoluiu! Pressione G para se transformar.",
 "transform.arcane_legacy.locked":"Você precisa do nível 25 para se transformar.","transform.arcane_legacy.cooldown":"Transformação em recarga: %ss",
 "transform.arcane_legacy.stage.1":"Aura Desperta","transform.arcane_legacy.stage.2":"Forma Ascendida","transform.arcane_legacy.stage.3":"Forma Soberana","transform.arcane_legacy.stage.4":"FORMA LENDÁRIA",
 "transform.arcane_legacy.name.1":"Aura Desperta","transform.arcane_legacy.name.2":"Forma Ascendida","transform.arcane_legacy.name.3":"Forma Soberana","transform.arcane_legacy.name.4":"Forma Lendária",
 "cast.arcane_legacy.locked":"Habilidade bloqueada — requer nível %s","cast.arcane_legacy.passive":"Esta habilidade é passiva.","cast.arcane_legacy.nohealth":"Vida insuficiente para o sacrifício!","cast.arcane_legacy.nomana":"Energia insuficiente!",
 "boss.arcane_legacy.phase":"⚔ FASE %s ⚔","boss.arcane_legacy.defeated":"%s foi derrotado!",
 "tooltip.arcane_legacy.damage":"Dano de ataque: %s","tooltip.arcane_legacy.upgrade":"Evolução: +%s/%s","tooltip.arcane_legacy.seal":"Use para invocar o chefe à sua frente.",
 "tooltip.arcane_legacy.weapon.blade":"Lâmina Arcana","tooltip.arcane_legacy.weapon.blade.desc":"Botão direito: Investida cortante que fere tudo à frente (15 de energia).",
 "tooltip.arcane_legacy.weapon.spear":"Lança Arcana","tooltip.arcane_legacy.weapon.spear.desc":"Botão direito: Estocada de longo alcance que atravessa inimigos (15 de energia).",
 "tooltip.arcane_legacy.weapon.staff":"Cajado Arcano","tooltip.arcane_legacy.weapon.staff.desc":"Botão direito: Projétil mágico da sua classe. Amplifica o poder mágico (15 de energia).",
 "weapon.arcane_legacy.blade":"Lâmina Arcana %s","weapon.arcane_legacy.spear":"Lança Arcana %s","weapon.arcane_legacy.staff":"Cajado Arcano %s",
 "upgrade.arcane_legacy.nohold":"Segure uma arma arcana na mão principal.","upgrade.arcane_legacy.max":"A arma já está no nível máximo.","upgrade.arcane_legacy.missing":"Materiais insuficientes: %s Essências + %s Corações de Chefe.","upgrade.arcane_legacy.done":"Arma evoluída para +%s!",
 "core.arcane_legacy.already":"Você já despertou seu poder.","item.arcane_legacy.arcane_core":"Núcleo Arcano","item.arcane_legacy.arcane_core.tip1":"Um cristal pulsando com poder primordial.","item.arcane_legacy.arcane_core.tip2":"Segure o botão direito para despertar.",
 "item.arcane_legacy.arcane_essence":"Essência Arcana","item.arcane_legacy.boss_heart":"Coração de Chefe","itemGroup.arcane_legacy.main":"Arcane Legacy",
 "key.arcane_legacy.menu":"Abrir menu Arcano","key.arcane_legacy.transform":"Transformar","category.arcane_legacy":"Arcane Legacy",
 "effect.arcane_legacy.mark":"Marca Arcana","effect.arcane_legacy.transform":"Transformação",
 "stat.arcane_legacy.mana":"Energia: %s / %s",
 "tab.arcane_legacy.character":"Personagem","tab.arcane_legacy.powers":"Poderes","tab.arcane_legacy.skills":"Habilidades","tab.arcane_legacy.arsenal":"Arsenal","tab.arcane_legacy.evolution":"Evolução",
 "screen.arcane_legacy.title":"ARCANE LEGACY","screen.arcane_legacy.sleeping":"Poder adormecido — encontre o Núcleo Arcano","screen.arcane_legacy.points":"Pontos: %s",
 "screen.arcane_legacy.hint":"K fechar • 1-5 trocar de aba • Z X C V B habilidades • G transformar",
 "screen.arcane_legacy.no_class":"Poder adormecido","screen.arcane_legacy.no_class.desc":"Encontre o Núcleo Arcano em estruturas, masmorras e tesouros. Ao usá-lo, uma classe de poder será escolhida para você, influenciada pelo ambiente ao seu redor.",
 "screen.arcane_legacy.transform.locked":"Transformação: nível 25","screen.arcane_legacy.transform.stage":"Forma: %s","screen.arcane_legacy.transform.active":"Transformado! %ss restantes","screen.arcane_legacy.transform.press":"Pressione [%s] para se transformar",
 "screen.arcane_legacy.one_class":"Cada jogador possui apenas uma classe principal.","screen.arcane_legacy.powers.hint":"Passe o mouse sobre uma classe para ver seus detalhes. Seu poder é escolhido no despertar.",
 "screen.arcane_legacy.skill_tree":"Árvore de habilidades — %s","screen.arcane_legacy.passive":"Passiva","screen.arcane_legacy.cost":"Energia %s • Recarga %ss","screen.arcane_legacy.blood":"vida",
 "screen.arcane_legacy.cost_essence":"Essência Arcana: %s (você tem %s)","screen.arcane_legacy.cost_heart":"Coração de Chefe: %s (você tem %s)",
 "screen.arcane_legacy.upgrade":"Evoluir arma","screen.arcane_legacy.upgrade_max":"Nível máximo","screen.arcane_legacy.hold_weapon":"Nenhuma arma arcana na mão","screen.arcane_legacy.hold_weapon.desc":"Segure uma Lâmina, Lança ou Cajado Arcano na mão principal para evoluí-la com Essências Arcanas e Corações de Chefe.",
 "screen.arcane_legacy.rarities":"Raridades","screen.arcane_legacy.rarity_stats":"+%s dano • %s durab.","screen.arcane_legacy.arsenal_note":"Chefes dropam armas Épicas ou superiores.",
 "screen.arcane_legacy.attributes":"Atributos","screen.arcane_legacy.titles":"Títulos","screen.arcane_legacy.transformations":"Transformações","screen.arcane_legacy.activate":"Transformar [G]","screen.arcane_legacy.deactivate":"Encerrar transformação"})
for r in RAR: L[f"rarity.arcane_legacy.{r}"]=RN[r]
for k,n in BOSSES.items():
    L[f"entity.arcane_legacy.boss_{k}"]=n; L[f"item.arcane_legacy.seal_{k}"]=f"Selo: {n}"; L[f"item.arcane_legacy.boss_{k}_spawn_egg"]=f"Ovo de {n}"
TN={"blade":"Lâmina Arcana","spear":"Lança Arcana","staff":"Cajado Arcano"}
for t in TYPES:
    for r in RAR: L[f"item.arcane_legacy.{t}_{r}"]=f"{TN[t]} {RN[r]}"
for i in range(1,6): pass
for i,c in enumerate(CL):
    pass
for slot in range(5): pass
for k in range(5): L[f"key.arcane_legacy.cast{k+1}"]=f"Habilidade {k+1}"
L["boss.arcane_legacy.phase"]="⚔ FASE %s ⚔"
wr(os.path.join(A,"lang","pt_br.json"),L); wr(os.path.join(A,"lang","en_us.json"),L)

# modelos de item
def model(name,parent,tex=None):
    wr(os.path.join(A,"models","item",name+".json"),{"parent":parent,"textures":{"layer0":"arcane_legacy:item/"+(tex or name)}})
for t in TYPES:
    for r in RAR: model(f"{t}_{r}","minecraft:item/handheld")
for n in ("arcane_core","arcane_essence","boss_heart"): model(n,"minecraft:item/generated")
for k in BOSSES:
    model(f"seal_{k}","minecraft:item/generated")
    wr(os.path.join(A,"models","item",f"boss_{k}_spawn_egg.json"),{"parent":"minecraft:item/template_spawn_egg"})
# partículas
for c in CL: wr(os.path.join(A,"particles",f"spark_{c}.json"),{"textures":["arcane_legacy:arcane_spark"]})

# loot tables de chefes
def item(n,w=1): return {"type":"minecraft:item","name":"arcane_legacy:"+n,"weight":w}
for k in BOSSES:
    weapons=[]
    for t in TYPES:
        weapons+= [item(f"{t}_epic",6),item(f"{t}_legendary",3),item(f"{t}_mythic",1)]
    wr(os.path.join(D,"loot_tables","entities",f"boss_{k}.json"),{"type":"minecraft:entity","pools":[
      {"rolls":1,"entries":[item("boss_heart")]},
      {"rolls":{"type":"minecraft:uniform","min":6,"max":12},"entries":[item("arcane_essence")]},
      {"rolls":1,"entries":weapons},
      {"rolls":1,"entries":[{"type":"minecraft:item","name":"minecraft:nether_star"}],"conditions":[{"condition":"minecraft:random_chance","chance":0.25}]}]})
# receitas
def ing(n,c=1): return [{"item":n}]*c
SEAL={"guardian_flame":ing("arcane_legacy:arcane_essence",4)+ing("minecraft:blaze_rod",3),
      "frozen_king":ing("arcane_legacy:arcane_essence",4)+ing("minecraft:blue_ice",3),
      "abyss_dragon":ing("arcane_legacy:arcane_essence",5)+ing("minecraft:echo_shard",2)+ing("minecraft:ender_eye",2),
      "cosmic_titan":ing("arcane_legacy:arcane_essence",6)+ing("minecraft:nether_star")+ing("minecraft:amethyst_shard",2),
      "arcane_devourer":ing("arcane_legacy:arcane_essence",7)+ing("arcane_legacy:boss_heart")+ing("minecraft:nether_star")}
for k,v in SEAL.items():
    wr(os.path.join(D,"recipes",f"seal_{k}.json"),{"type":"minecraft:crafting_shapeless","category":"misc","ingredients":v,"result":{"item":f"arcane_legacy:seal_{k}"}})
print("dados ok")
