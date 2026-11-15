import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "src" / "main" / "java" / "org" / "renting" / "rentingservice"

COMMON_FILES = {
    "exception",
    "dto/error",
    "dto/common",
    "util/TokenHashUtils.java",
    "security/JwtTokenProvider.java",
    "security/JwtAuthenticationFilter.java",
    "security/SecurityUtils.java",
    "security/UserPrincipal.java",
}

MODULES = {
    "renting-user-service": {
        "pkg": "org.renting.user",
        "paths": [
            "controller/AuthController.java",
            "controller/UserController.java",
            "service/AuthService.java",
            "service/UserService.java",
            "service/EmailService.java",
            "security/CustomUserDetailsService.java",
            "domain/entity/UserEntity.java",
            "domain/entity/RefreshTokenEntity.java",
            "domain/entity/EmailVerificationTokenEntity.java",
            "repository/UserRepository.java",
            "repository/RefreshTokenRepository.java",
            "repository/EmailVerificationTokenRepository.java",
            "dto/auth",
            "dto/user/UserMeResponse.java",
            "dto/user/UpdateMeRequest.java",
            "mapper/UserMapper.java",
            "config/OpenApiConfig.java",
        ],
    },
    "renting-listing-service": {
        "pkg": "org.renting.listing",
        "paths": [
            "controller/ListingController.java",
            "service/ListingService.java",
            "mapper/ListingMapper.java",
            "domain/entity/ListingEntity.java",
            "domain/entity/ListingDailyEntity.java",
            "domain/entity/ListingMonthlyEntity.java",
            "domain/entity/ListingPhotoEntity.java",
            "domain/enums/HouseType.java",
            "domain/enums/RentMode.java",
            "repository/ListingRepository.java",
            "repository/ListingPhotoRepository.java",
            "repository/spec/ListingSpecifications.java",
            "dto/listing",
            "util/GeoUtils.java",
            "config/OpenApiConfig.java",
        ],
    },
    "renting-booking-service": {
        "pkg": "org.renting.booking",
        "paths": [
            "controller/BookingController.java",
            "controller/PaymentController.java",
            "service/BookingService.java",
            "service/PaymentService.java",
            "service/payment",
            "mapper/BookingMapper.java",
            "mapper/PaymentMapper.java",
            "domain/entity/BookingEntity.java",
            "domain/entity/PaymentEntity.java",
            "domain/enums/BookingStatus.java",
            "domain/enums/PaymentStatus.java",
            "domain/enums/PaymentMethod.java",
            "domain/enums/RentMode.java",
            "repository/BookingRepository.java",
            "repository/PaymentRepository.java",
            "dto/booking",
            "dto/payment",
            "config/OpenApiConfig.java",
        ],
    },
    "renting-communication-service": {
        "pkg": "org.renting.communication",
        "paths": [
            "controller/RentController.java",
            "controller/ChatController.java",
            "service/RentService.java",
            "service/ChatService.java",
            "mapper/RentMapper.java",
            "mapper/ChatMapper.java",
            "domain/entity/RentEntity.java",
            "domain/entity/ChatEntity.java",
            "domain/entity/MessageEntity.java",
            "domain/enums/RentStatus.java",
            "domain/enums/CommunicationMethod.java",
            "domain/enums/RentMode.java",
            "repository/RentRepository.java",
            "repository/ChatRepository.java",
            "repository/MessageRepository.java",
            "dto/rent",
            "dto/chat",
            "config/OpenApiConfig.java",
        ],
    },
}

COMMON_IMPORTS = [
    "org.renting.rentingservice.exception",
    "org.renting.rentingservice.dto.error",
    "org.renting.rentingservice.dto.common",
    "org.renting.rentingservice.util.TokenHashUtils",
    "org.renting.rentingservice.security.JwtTokenProvider",
    "org.renting.rentingservice.security.JwtAuthenticationFilter",
    "org.renting.rentingservice.security.SecurityUtils",
    "org.renting.rentingservice.security.UserPrincipal",
]


def rewrite(text: str, pkg: str) -> str:
    for old in COMMON_IMPORTS:
        text = text.replace(old, old.replace("org.renting.rentingservice", "org.renting.common"))
    return text.replace("org.renting.rentingservice", pkg)


def java_root(module: str) -> Path:
    return ROOT / module / "src" / "main" / "java"


def copy_tree(rel: str, module: str, pkg: str) -> None:
    source = SRC / rel
    if source.is_dir():
        for file in source.rglob("*.java"):
            copy_file(file.relative_to(SRC).as_posix(), module, pkg)
    else:
        copy_file(rel, module, pkg)


def copy_file(rel: str, module: str, pkg: str) -> None:
    source = SRC / rel
    if not source.exists():
        raise SystemExit(f"missing {source}")
    dest = java_root(module) / Path(*pkg.split(".")) / rel
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_text(rewrite(source.read_text(encoding="utf-8"), pkg), encoding="utf-8")
    print(dest.relative_to(ROOT))


def main() -> None:
    copy_tree_common()
    for module, spec in MODULES.items():
        for rel in spec["paths"]:
            copy_tree(rel, module, spec["pkg"])
    mig = ROOT / "renting-db-migrator" / "src" / "main" / "resources" / "db" / "migration"
    if mig.exists():
        shutil.rmtree(mig)
    shutil.copytree(ROOT / "src" / "main" / "resources" / "db" / "migration", mig)
    print("migrations copied")


def copy_tree_common() -> None:
    for rel in COMMON_FILES:
        copy_tree(rel, "renting-common", "org.renting.common")


if __name__ == "__main__":
    main()
