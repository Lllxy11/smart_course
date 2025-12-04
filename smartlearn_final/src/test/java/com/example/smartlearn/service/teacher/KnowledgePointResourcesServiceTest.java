package com.example.smartlearn;

import com.example.smartlearn.exception.ResourceNotFoundException;
import com.example.smartlearn.model.ClassResource;
import com.example.smartlearn.model.KnowledgePoint;
import com.example.smartlearn.model.KnowledgePointResource;
import com.example.smartlearn.model.ResourceKnowledgePointRecommendation;
import com.example.smartlearn.repository.ClassResourceRepository;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.KnowledgePointResourcesRepository;
import com.example.smartlearn.repository.ResourceKnowledgePointRecommendationRepository;
import com.example.smartlearn.service.teacher.KnowledgePointResourcesService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class KnowledgePointResourcesServiceTest {

    @Mock
    private KnowledgePointResourcesRepository kprRepo;

    @Mock
    private KnowledgePointRepository kpRepo;

    @Mock
    private ClassResourceRepository resourceRepo;

    @Mock
    private ResourceKnowledgePointRecommendationRepository recRepo;

    @InjectMocks
    private KnowledgePointResourcesService service;

    private ClassResource mockResource;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        mockResource = new ClassResource();
        mockResource.setResourceId(1L);
        mockResource.setIsNew(1);
    }

    @Test
    void testGetKnowledgePointIds() {
        when(kprRepo.findKnowledgePointIdsByResourceId(1L))
                .thenReturn(Arrays.asList(101L, 102L));

        List<Long> result = service.getKnowledgePointIds(1L);

        assertEquals(2, result.size());
        assertTrue(result.contains(101L));
        assertTrue(result.contains(102L));
        verify(kprRepo, times(1)).findKnowledgePointIdsByResourceId(1L);
    }

    @Test
    void testGetKnowledgePointsByCourse() {
        KnowledgePoint kp1 = new KnowledgePoint();
        kp1.setName("数学");
        KnowledgePoint kp2 = new KnowledgePoint();
        kp2.setName("物理");

        when(kpRepo.findByCourse_CourseId(10L))
                .thenReturn(Arrays.asList(kp1, kp2));

        List<KnowledgePoint> list = service.getKnowledgePointsByCourse(10L);

        assertEquals(2, list.size());
        assertEquals("数学", list.get(0).getName());
        assertEquals("物理", list.get(1).getName());
    }

    @Test
    void testUpdateResourceKnowledgePoints() {
        when(resourceRepo.findByResourceId(1L)).thenReturn(Optional.of(mockResource));
        when(kprRepo.findKnowledgePointIdsByResourceId(1L)).thenReturn(Arrays.asList(101L, 102L));

        List<Long> newSelection = Arrays.asList(102L, 103L);
        KnowledgePoint kp103 = new KnowledgePoint();
        kp103.setId(103L);
        when(kpRepo.findById(103L)).thenReturn(Optional.of(kp103));

        service.updateResourceKnowledgePoints(1L, newSelection);

        verify(kprRepo, times(1)).deleteByResourceIdAndKnowledgePointId(1L, 101L);
        verify(kprRepo, times(1)).save(any(KnowledgePointResource.class));
    }

    @Test
    void testUpdateIsNewFlag() {
        when(resourceRepo.findByResourceId(1L)).thenReturn(Optional.of(mockResource));

        service.updateIsNewFlag(1L, false);

        assertEquals(0, mockResource.getIsNew());
        verify(resourceRepo, times(1)).save(mockResource);
    }

    @Test
    void testSearchKnowledgePoints() {
        KnowledgePoint kp1 = new KnowledgePoint();
        kp1.setName("线性代数");

        when(kpRepo.findByCourse_CourseIdAndNameContaining(10L, "线性代数"))
                .thenReturn(Collections.singletonList(kp1));

        List<KnowledgePoint> list = service.searchKnowledgePoints(10L, "线性代数");

        assertEquals(1, list.size());
        assertEquals("线性代数", list.get(0).getName());
    }

    @Test
    void testGetPendingRecommendations() {
        ResourceKnowledgePointRecommendation rec = new ResourceKnowledgePointRecommendation();
        rec.setId(1L);

        when(recRepo.findPendingByResourceId(1L))
                .thenReturn(Collections.singletonList(rec));

        List<ResourceKnowledgePointRecommendation> result = service.getPendingRecommendations(1L, 10L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
    }

    @Test
    void testClearRecommendations() {
        service.clearRecommendations(1L);
        verify(recRepo, times(1)).deleteByResourceId(1L);
    }

    @Test
    void testUpdateRecommendationStatus() {
        service.updateRecommendationStatus(100L,
                ResourceKnowledgePointRecommendation.Status.ACCEPTED);

        verify(recRepo, times(1))
                .updateStatus(100L, ResourceKnowledgePointRecommendation.Status.ACCEPTED);
    }
}
