class_name FilmsCompetences
## Écrit par outils/films_competences.sh : ne pas modifier à la main.
## Par compétence : son film dans films/, quand commence le rang 3, la durée,
## et les boutons à montrer : [nom, début, fin, tenu jusqu'au bout ?], en secondes.

const FILMS := {
	0: {"nom": "rot", "coupe": 3.6, "duree": 7.2, "gestes": [["ROT", 0.37, 0.5], ["ROT", 3.97, 4.1]]},
	1: {"nom": "elan", "coupe": 5.0, "duree": 10.0, "gestes": [["CASSER", 0.33, 1.27, true], ["CASSER", 2.23, 3.17, true], ["CASSER", 4.13, 4.15], ["CASSER", 5.33, 6.07, true], ["CASSER", 7.03, 7.77, true], ["CASSER", 8.7, 9.43, true]]},
	2: {"nom": "boule", "coupe": 2.7, "duree": 5.9, "gestes": [["COUP DE BOULE", 0.33, 0.47], ["COUP DE BOULE", 3.03, 3.17]]},
	3: {"nom": "plongeon", "coupe": 3.8, "duree": 7.6, "gestes": [["SAUT", 0.33, 0.43], ["SAUT", 0.87, 0.97], ["CASSER", 1.5, 1.6], ["SAUT", 4.13, 4.23], ["SAUT", 4.67, 4.77], ["CASSER", 5.3, 5.4]]},
	4: {"nom": "onde", "coupe": 3.4, "duree": 6.8, "gestes": [["CASSER", 0.57, 0.67], ["CASSER", 3.97, 4.07]]},
	5: {"nom": "toupie", "coupe": 4.2, "duree": 8.4, "gestes": [["TOUPIE", 0.33, 0.47], ["TOUPIE", 4.53, 4.67]]},
	6: {"nom": "tete", "coupe": 4.4, "duree": 8.8, "gestes": [["SPRINT", 0.27, 0.43], ["SPRINT", 4.67, 4.83]]},
	7: {"nom": "plat", "coupe": 4.4, "duree": 8.8, "gestes": [["PLAT DU VENTRE", 0.33, 0.47], ["PLAT DU VENTRE", 4.73, 4.87]]},
	8: {"nom": "double", "coupe": 3.4, "duree": 6.8, "gestes": [["SAUT", 0.43, 0.53], ["SAUT", 0.87, 0.97], ["SAUT", 3.83, 3.93], ["SAUT", 4.3, 4.4]]},
	9: {"nom": "eclair", "coupe": 4.4, "duree": 8.8, "gestes": [["ROULADE", 0.33, 0.43], ["ROULADE", 1.63, 1.73], ["ROULADE", 2.93, 3.03], ["ROULADE", 4.23, 4.33], ["ROULADE", 4.73, 4.83], ["ROULADE", 5.6, 5.7], ["ROULADE", 6.43, 6.53], ["ROULADE", 7.3, 7.4], ["ROULADE", 8.13, 8.23]]},
	10: {"nom": "plane", "coupe": 4.6, "duree": 9.2, "gestes": [["SAUT", 0.27, 0.37], ["SAUT", 0.63, 7.3], ["SAUT", 4.87, 4.97], ["SAUT", 5.23, 11.9]]},
	11: {"nom": "triple", "coupe": 4.0, "duree": 8.0, "gestes": [["SAUT", 0.33, 0.43], ["SAUT", 0.83, 0.93], ["SAUT", 1.33, 1.43], ["SAUT", 4.33, 4.43], ["SAUT", 4.83, 4.93], ["SAUT", 5.33, 5.43], ["SAUT", 5.83, 5.93], ["SAUT", 6.33, 6.43]]},
	12: {"nom": "grande", "coupe": 2.5, "duree": 5.0, "gestes": [["ROULADE", 0.53, 0.67], ["ROULADE", 3.03, 3.17]]},
	13: {"nom": "fusee", "coupe": 5.0, "duree": 10.0, "gestes": [["SAUT", 0.27, 0.37], ["SAUT", 0.63, 7.3], ["SAUT", 5.27, 5.37], ["SAUT", 5.63, 12.3]]},
	14: {"nom": "fulgurant", "coupe": 4.4, "duree": 8.8, "gestes": [["SPRINT", 0.23, 0.4], ["SPRINT", 4.63, 4.8]]},
	15: {"nom": "vol", "coupe": 5.4, "duree": 10.8, "gestes": [["SAUT", 0.27, 1.17], ["SAUT", 5.67, 6.57]]},
	16: {"nom": "colosse", "coupe": 5.0, "duree": 10.0, "gestes": [["SOULEVER", 0.33, 0.47], ["JETER", 2.17, 2.3], ["SOULEVER", 5.33, 5.47], ["JETER", 6.67, 6.8]]},
	17: {"nom": "supersonique", "coupe": 2.9, "duree": 5.8, "gestes": [["TURBO", 0.47, 0.6], ["TURBO", 3.37, 3.5]]},
	18: {"nom": "meteore", "coupe": 4.6, "duree": 9.2, "gestes": [["CASSER", 0.3, 0.43], ["CASSER", 4.9, 5.03]]},
	19: {"nom": "demenageur", "coupe": 4.2, "duree": 8.4, "gestes": [["JETER", 0.5, 0.63], ["JETER", 4.7, 4.83]]},
	20: {"nom": "comete", "coupe": 4.6, "duree": 9.2, "gestes": [["CASSER", 0.3, 0.43], ["CASSER", 4.9, 5.03]]},
}
