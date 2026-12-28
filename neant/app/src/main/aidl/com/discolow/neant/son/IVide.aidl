package com.discolow.neant.son;

interface IVide {
    /** Numéro réservé par Shizuku : appelé quand le service doit disparaître. */
    void destroy() = 16777114;
    /** Commence à avaler le son. Renvoie null si tout va bien, sinon l'explication de l'échec. */
    String demarrer() = 1;
}
