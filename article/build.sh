#!/bin/sh
set -eu

cd "$(dirname "$0")"
pdflatex -interaction=nonstopmode -halt-on-error softwarex_aman_ai.tex
pdflatex -interaction=nonstopmode -halt-on-error softwarex_aman_ai.tex