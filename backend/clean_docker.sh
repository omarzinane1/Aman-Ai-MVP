#!/bin/bash
echo "🚨 Début de la purge complète de Docker..."

# 1. Arrêt du service Docker pour libérer les verrous AppArmor
echo "🔌 Arrêt des services Docker..."
sudo systemctl stop snap.docker.dockerd.service 2>/dev/null || true
sudo systemctl stop docker 2>/dev/null || true

# 2. Relancement propre du démon
echo "⚙️ Redémarrage des services Docker..."
sudo systemctl start snap.docker.dockerd.service 2>/dev/null || true
sudo systemctl start docker 2>/dev/null || true

# Attendre que le socket soit initialisé
echo "⏳ Attente de l'initialisation du service Docker..."
sleep 5

# 3. Suppression de tous les conteneurs existants (actifs et inactifs)
echo "🗑️ Suppression des conteneurs..."
sudo docker rm -f $(sudo docker ps -aq) 2>/dev/null || true

# 4. Suppression de toutes les images Docker locales
echo "📦 Suppression de toutes les images..."
sudo docker rmi -f $(sudo docker images -aq) 2>/dev/null || true

# 5. Purge complète du système
echo "🧹 Nettoyage des volumes et réseaux orphelins..."
sudo docker system prune -a --volumes -f

echo "✅ Purge terminée ! Votre système Docker est totalement propre."
