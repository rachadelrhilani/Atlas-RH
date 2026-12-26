# Démo du pipeline Jenkins

> Le vendredi 25 décembre 2026 est passé (date actuelle : samedi 26 décembre 2026).
> Ce déroulé est prêt pour une nouvelle date, mais la démonstration et sa capture
> restent à faire : Jenkins et Docker ne sont pas disponibles dans l'environnement
> actuel.

## Préparation requise

- Intégrer le `Jenkinsfile`, `compose.yaml` et la configuration Jenkins sur `main`.
- Vérifier que Jenkins détecte `main`, que le polling SCM est actif et que les
  credentials SonarQube et Docker Hub sont configurés dans Jenkins, jamais dans Git.
- S'assurer que MySQL est démarré et que l'agent Jenkins peut exécuter Maven et Docker.
- Lancer une exécution complète sur le commit `main` à présenter et confirmer que
  les six étapes sont vertes : tests, archivage JaCoCo, analyse SonarQube, Quality
  Gate, construction Docker et publication Docker Hub.
- Prévoir un navigateur connecté à Jenkins, le lien du build, le hash du commit et
  un accès en lecture aux rapports SonarQube. Ne pas utiliser de vrais secrets dans
  les captures.

## Déroulé — 45 minutes

| Durée | Séquence | Démonstration |
| --- | --- | --- |
| 0–10 min | Démo | Présenter le dépôt et le job Multibranch, montrer le commit `main` et son build vert, parcourir les étapes et les artefacts JaCoCo, puis montrer la Quality Gate et les tags d'image publiés. |
| 10–20 min | Explication | Expliquer le déclenchement SCM (polling toutes les deux minutes), le rôle de chaque étape, les credentials Jenkins et le fait que seule `main` publie sur Docker Hub. |
| 20–35 min | Questions / réponses | Répondre aux questions sur le déclenchement, les échecs, les seuils de qualité, les secrets, les artefacts et la publication. |
| 35–45 min | Mise en situation | Sur une branche de démonstration, introduire un échec de test contrôlé, observer l'arrêt du pipeline avant les étapes de publication, corriger le test et relancer le build. Ne pas introduire volontairement d'échec sur `main`. |

## Capture à réaliser

Après le build vert réel sur `main`, enregistrer une capture de la vue du pipeline
Jenkins montrant le nom du job, la branche, le numéro de build et toutes les étapes
en succès. Vérifier qu'aucun secret ni jeton n'est visible. La capture n'est pas
incluse tant qu'un build Jenkins réel n'a pas été exécuté.
