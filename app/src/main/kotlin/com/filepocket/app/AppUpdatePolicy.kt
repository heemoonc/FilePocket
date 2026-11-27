package com.filepocket.app

internal fun validateAppUpdate(currentPackage: String, candidatePackage: String, currentVersion: Long, candidateVersion: Long, matchingSignatures: Boolean) {
    require(candidatePackage == currentPackage) { appText("파일포켓 APK를 선택해 주세요.") }
    require(matchingSignatures) { appText("설치된 앱과 서명이 다릅니다. 같은 배포처의 APK를 선택해 주세요.") }
    require(candidateVersion > currentVersion) { appText("현재보다 새 버전의 APK를 선택해 주세요.") }
}
