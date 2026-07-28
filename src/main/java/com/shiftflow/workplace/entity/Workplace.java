package com.shiftflow.workplace.entity;

import com.shiftflow.global.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "workplaces")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class Workplace extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String wifiSsid;

    @Builder.Default
    @Column(nullable = false)
    private Boolean isActive = true;

    public void updateInfo(String address, String wifiSsid) {
        this.address = address;
        this.wifiSsid = wifiSsid;
    }

    public void activate() {
        this.isActive = true;
    }

    public void deactivate() {
        this.isActive = false;
    }


    // Entity, Service 모두 비즈니스 로직에 대한 책임
    // Entity <- 개별 엔터티에 적용되는 책임 / 비즈니스 로직
    // Service <- 여러 엔터티에 걸쳐서 적용되는 책임 (새로운 워크플레이스 생성 요청 <- 중복이 존재하지 않는지 전체 워크플레이스 탐색 필요), 다른 도메인과관 련된 내용..
    // 도메인 기준으로 나눴음. workplace (entity, service, repository), attendance (entity, service, repository)
    // "workplace가 근무지 정보를 attendance에 제공한다." attendance (출근) 관리에 있어서 근무지 정보를 어떻게 받아와야 하나?
    // 1. workplace의 repository를 통해서 직접 데이터를 조회한다.
    // 2. workplace의 service를 통해서 service가 제공하는 책임 내에서 조회한다. <- O
    // -> 도메인간의 요청은 경계 사이를 가로지르는 interface를 통해야 한다.
    // Use-case: 도메인에서 외부(다른 도메인, 혹은 클라이언트) 제공하는 기능 명세서 - 인터페이스
    // - WorkplaceQueryUseCase, WorkplaceWriteUseCase
    /*

    // 인터페이스 분리 원칙 (ISP - SOLID)

    public interface WorkplaceQueryUseCase {
        Optional<Workplace> getWorkplaceByCode(String code);
        List<Workplace> searchWorkplacesByKeyword(String keyword);
        // 좀 복잡한 Query(인터 도메인)가 필요 <- 간단한 Repository 만으로 끝나지 않을 수 있음. 경우에 따라서는 Native Query + Projection Dto 필요.
        // Query 전용 Repository를 별개로 가져가는 경우가 있음. QueryDSL + 커스텀 JPA Repository
    }

    public interface WorkplaceWriteUseCase {
        // 그냥 Entity 속성 업데이트, 채워서 생성. 간단한 SimpleJpaRepository 기반 구현 가능.
        // but, 그 과정에서 복잡한 비즈니스 로직 적용 가능성 높음.
        Workplace updateWorkplace(WorkplaceUpdateDto dto);
        Workplace createWorkplace(WorkplaceCreateDto dto);
    }

    public class WorkplaceService implements WorkplaceQueryUseCase, WorkplaceWriteUseCase {

        @Override
        public Optional<Workplace> getWorkplaceByCode(String code) {
        ...
        }

        @Override
        public Workplace updateWorkplace(WorkplaceUpdateDto dto) {
        ...
        }

        @Override
        public Workplace createWorkplace(WorkplaceCreateDto dto) {
        ...
        }
    }

    --> 두 개로 분리 WorkplaceQueryService(복잡한 join 기반 쿼리 적용) / WorkplaceCommandService(비즈니스 로직 적용 - 대체로 단일 엔터티 대상 작업)

    public class AttendanceService implements AttendanceUseCase {

        private WorkplaceQueryUseCase workplaceQueryUseCase;

        ... {
            // workplace 정보를 얻고 싶음.
            Workplace wp = workplaceQueryUseCase.getWorkplaceByCode(code).orElse();
            // updateWorkplace, createWorkplace 시그니처가 AttendanceService 노출되지 않는다. 왜? 필요없고, usecase 의존성을 선언했기 때문에.
        }
    }

     */
}