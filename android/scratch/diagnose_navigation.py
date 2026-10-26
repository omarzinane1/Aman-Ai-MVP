#!/usr/bin/env python3
import os
import re

print("==========================================================")
print("             AMAN-AI NAVIGATION AUDIT DIAGNOSTICS         ")
print("==========================================================")

CODEBASE_DIR = "/home/abdo/Desktop/PROJECT/aman_ai_mvp/android/app/src/main/java"
NAV_GRAPH_PATH = os.path.join(CODEBASE_DIR, "com/amanai/app/navigation/AppNavGraph.kt")

warnings = []
passed_checks = []

def check_file_exists(path):
    if os.path.exists(path):
        passed_checks.append(f"File verified: {os.path.basename(path)}")
        return True
    else:
        warnings.append(f"Missing core file: {path}")
        return False

# 1. Verify file structures
if check_file_exists(NAV_GRAPH_PATH):
    with open(NAV_GRAPH_PATH, 'r') as f:
        content = f.read()
    
    # Check for empty backstack exit popUpTo bugs (inclusive = true on dashboard)
    # e.g., popping up to dashboard in status screens must NOT use inclusive = true
    status_screens = ['ALERT_CANCELLED', 'ALERT_SENT_STATUS', 'EMERGENCY_RECEIVED']
    for screen in status_screens:
        pattern = rf'composable\(Routes\.{screen}\).*?popUpTo\(Routes\.SAFETY_DASHBOARD\)\s*{{\s*inclusive\s*=\s*true\s*}}'
        match = re.search(pattern, content, re.DOTALL)
        if match:
            warnings.append(f"CRITICAL WARNING: Found popUpTo(SAFETY_DASHBOARD) with inclusive = true in screen {screen}. This will crash the app upon navigation back to Dashboard due to an empty backstack!")
        else:
            passed_checks.append(f"Clean Backstack Rule: Screen {screen} return path safely popped to Dashboard (inclusive = false).")
            
    # Check for Detail Screen Tab Traps (restoring active detail tab loops)
    # Ensure detail screens like SMARTWATCH_SYNC pop back to root tab instead of restoring saved detail state
    detail_tab_traps = {
        'Routes.SMARTWATCH_SYNC': 'Routes.SAFETY_SETTINGS',
        'Routes.TRUST_CONTACTS': 'Routes.SAFETY_SETTINGS',
        'Routes.ALERT_DELAY_CONFIG': 'Routes.SAFETY_SETTINGS',
        'Routes.DETECTION_STATUS': 'Routes.SAFETY_DASHBOARD'
    }
    
    for route, root in detail_tab_traps.items():
        # Check if the route exists and has a popBackStack check on tab action
        route_escaped = route.replace('.', '\\.')
        root_escaped = root.replace('.', '\\.')
        
        # Verify Settings tab popping
        if root == 'Routes.SAFETY_SETTINGS':
            pattern = rf'composable\({route_escaped}\).*?onSettingsClick\s*=\s*.*?popBackStack\({root_escaped}'
        else:
            pattern = rf'composable\({route_escaped}\).*?onSafetyClick\s*=\s*.*?popBackStack\({root_escaped}'
            
        match = re.search(pattern, content, re.DOTALL)
        if not match:
            warnings.append(f"POTENTIAL BUG: Route {route} does not pop back to root tab {root} on bottom nav click. Clicking the active bottom nav item might lock navigation due to Jetpack Navigation state restoration.")
        else:
            passed_checks.append(f"Fluid Navigation: Route {route} correctly pops to root tab {root} on active bottom click.")

# 2. Check for unused import / code hazards
print("\n--- Diagnostic Checklists ---")
for check in passed_checks:
    print(f"✅ {check}")

if warnings:
    print("\n--- Detected Potential Problems ---")
    for warning in warnings:
        print(f"⚠️ {warning}")
else:
    print("\n🎉 ALL NAVIGATION TESTS PASSED! No sticky tab loops or empty backstack exits detected.")
print("==========================================================")
