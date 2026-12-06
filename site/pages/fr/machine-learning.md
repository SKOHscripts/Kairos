# Machine learning sur l’appareil, pour la vraie durée de tes tâches

Un modèle de machine learning qui apprend de tes tâches faites
combien de temps prendront les suivantes. Il est entraîné et exécuté entièrement
sur ton appareil : plus proches voisins sur ton historique, régression ridge en
repli, et une vérification sur tes propres données avant de changer quoi que ce
soit.

> **Une IA ? Non, du machine learning.** Pas de chatbot, pas de modèle géant,
> pas de cloud : juste du bon vieux machine learning, robuste et local, qui
> s’entraîne à chaque tâche que tu termines. Il ne garde que tes 500 dernières
> tâches faites et calcule 200 estimations en moins d’une seconde (mesuré à
> chaque build). Ton téléphone ne chauffera pas.

- **Par ressemblance, avec sa preuve.** Une tâche jamais faite (« Rapport
  trimestriel pour le conseil ») est comparée à tes tâches faites : mots du
  titre, type, points, projet. Sa durée est la médiane pondérée des plus proches,
  avec une fourchette (« ~45 min, entre 30 et 60 ») et la liste de ces tâches,
  leur temps réel et leur degré de ressemblance. Sans tâche proche, une petite
  régression sur le type et les points prend le relais, et le dit.
- **Seulement une fois qu’il a fait ses preuves.** Kairos rejoue le modèle sur
  tes 30 dernières tâches faites, sans lui montrer leur temps réel, et ne
  l’applique que s’il bat nettement la durée par défaut. Les Réglages montrent le
  résultat (« erreur médiane 12 %, contre 48 % pour la durée par défaut ») ;
  sinon l’estimation s’affiche « pas encore fiable » et ne change rien.
- **Ton rythme.** Si tu vas régulièrement moins vite le lundi matin ou plus vite
  le soir, il l’apprend de tes séances chronométrées et ajuste les tâches
  planifiées (« Ton rythme : +20 % le lundi »).
- **Il te tient au courant.** Quand des tâches faites déplacent l’estimation de
  tâches à faire, un bandeau (et au plus une notification par jour) le dit, avec
  l’avant et l’après. Les estimations saisies que le modèle conteste nettement te
  sont proposées à la revue, jamais changées sans toi.
- **Partout où la durée compte** : le plan de la journée, la carte
  « Maintenant », l’alerte de dépassement, le tri dans « À traiter », et les
  prévisions d’équipe, où chaque tâche estimée par le modèle est tirée dans sa
  propre fourchette apprise.
- **Privé et explicable par construction.** Rien n’est envoyé nulle part, pas de poids
  pré-entraînés, pas de boîte noire : seulement ton historique, et le même
  résultat au bit près sur Android, le bureau et le web. Mesuré sur des
  historiques simulés, il divise par plus de deux l’erreur médiane sur les titres
  nouveaux, et quand il n’y a rien à apprendre il reste à moins de 10 % de la
  durée par défaut. On peut le couper dans les Réglages.

## Comment l’estimation est choisie

Pour une tâche sans estimation saisie, Kairos suit ce chemin et s’arrête au
premier niveau dont la réponse est **fiable**. Un niveau qui a quelque chose à
dire mais trop peu d’exemples s’affiche « pas encore fiable », n’est jamais
appliqué, et la recherche continue.

1. **As-tu saisi une estimation ?** Oui : ton estimation l’emporte, rien n’est calculé.
2. **L’apprentissage est-il activé, et la tâche non reçue d’un manager ?** Non : la durée par défaut (étape 6).
3. **Niveau 1, même série** : au moins 3 occurrences chronométrées ? Oui : la médiane des 5 dernières, chronos
   oubliés écartés, arrondie à 5 min.
4. **Niveau 2, même titre** : au moins 3 tâches chronométrées ? Oui : la même médiane.
5. **Niveau 3, le modèle, sur ton appareil** :
   - au moins 12 tâches faites et chronométrées ? Non : la durée par défaut ;
   - au moins 3 voisins (ressemblance ≥ 25 %) ? Sinon, un type connu ou des points, pour la régression ? Ni l’un ni
     l’autre : la durée par défaut ;
   - la preuve : une erreur d’au plus 85 % de celle du défaut, sur tes 30 dernières tâches (au moins 6 testées) ?
     Non : la durée par défaut ;
   - oui : le facteur de rythme (jour et moment de la journée) l’ajuste, et tu obtiens une durée avec une fourchette.
6. **Niveau 4, la durée par défaut** (30 min sauf si tu la changes).

- **Ce qui compte comme exemple.** Tes tâches faites avec au moins 2 minutes de
  temps réel, dans le même espace (perso ou équipe). Une tâche reçue d’un
  manager n’est jamais estimée ainsi.
- **Niveaux 1 et 2.** Médiane des 5 dernières occurrences (Réglages :
  « occurrences considérées »), sans celles qui dépassent 3 fois la médiane (un
  chrono oublié), arrondie à 5 minutes. Fiable à partir de 3 exemples
  (Réglages : « occurrences nécessaires »). Une série suit une tâche récurrente
  même renommée ; les titres se comparent sans tenir compte de la casse ni des
  espaces autour.
- **Ressemblance (niveau 3).** Le titre pèse la moitié (mots entiers et groupes
  de trois lettres), le type 20 %, les points 20 %, l’étiquette de projet 10 %,
  comptés seulement sur ce que la tâche a renseigné. Les voisins sont les 5 plus
  proches, au-dessus de 25 %.
- **La preuve.** Le modèle est rejoué sur tes 30 dernières tâches faites, à
  chaque fois entraîné sur les seules plus anciennes. Au moins 6 doivent être
  testables, et son erreur médiane doit valoir au plus 85 % de celle de la durée
  par défaut. Si presque toutes tes tâches durent à peu près la durée par
  défaut, le modèle ne peut pas la battre et reste éteint : rien n’est perdu.
- **Ton rythme.** Un facteur par jour de la semaine ou par moment de la journée,
  appliqué aux seules estimations du modèle, seulement s’il est appris sur au
  moins 8 séances chronométrées du groupe, déplace l’estimation d’au moins 10 %
  et baisse nettement l’erreur. Il lui faut un jour planifié (et une heure fixe
  pour la partie « moment de la journée »).

**Ce que tu peux faire pour en tirer le meilleur**

| Tu peux | Ce que ça change |
|---|---|
| **Chronométrer tes tâches** avec le minuteur | Tout s’apprend des tâches faites et chronométrées : 3 suffisent pour une série ou un titre, le modèle démarre à 12. |
| **Renseigner type et points** | 20 % de la ressemblance chacun. Le repli par régression demande des points, ou un type utilisé sur au moins 3 tâches. |
| **Garder des titres cohérents** | Les mots du titre font la moitié de la ressemblance, et un titre identique est repris au niveau 2 sans le modèle. |
| **Ajouter une étiquette de projet** | 10 % de la ressemblance, quand la tâche en a une. |
| **Éviter les chronos oubliés** | Les durées au-delà de 3 fois la médiane sont ignorées. |
| **Planifier à une date, fixer une heure** | Le facteur de rythme demande un jour planifié, et une heure fixe pour le moment de la journée. |
| **Baisser « occurrences nécessaires »** | Les niveaux 1 et 2 répondent plus tôt (minimum 2), avec des estimations moins fiables. Les voisins restent à 3 au moins. |
| **Lire la ligne des Réglages** | « Erreur médiane 12 %, contre 48 % pour la durée par défaut » dit si la preuve est faite. |
