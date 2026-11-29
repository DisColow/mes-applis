"""Point d'entrée de MicBoard (aussi utilisé par PyInstaller)."""

import sys

if __name__ == "__main__":
    if "--selftest" in sys.argv:  # vérification de l'exe par la compilation (voir micboard/selftest.py)
        from micboard.selftest import main as selftest
        selftest(sys.argv)
    from micboard.app import main
    main()
